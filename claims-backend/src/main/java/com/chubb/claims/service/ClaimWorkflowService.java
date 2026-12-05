package com.chubb.claims.service;

import static com.chubb.claims.domain.ClaimStatus.*;

import com.chubb.claims.domain.ClaimStatus;
import com.chubb.claims.domain.Decision;
import com.chubb.claims.domain.Role;
import com.chubb.claims.domain.UserAccount;
import com.chubb.claims.dto.WorkflowRequests.*;
import com.chubb.claims.events.ClaimEvent;
import com.chubb.claims.events.ClaimEventPublisher;
import com.chubb.claims.events.ClaimEventType;
import com.chubb.claims.repo.UserRepository;
import com.chubb.claims.web.ApiException;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * All state changes of a claim. Every change = (1) conditional status UPDATE (it doubles as an optimistic lock:
 * 0 rows updated -> someone else moved the claim first -> 409), (2) the child-table row, (3) a history row for
 * the timeline, (4) a ClaimEvent for whoever must be told. Steps run in one DB transaction.
 */
@Service
public class ClaimWorkflowService {

    private record Ctx(String claimId, ClaimStatus status, long claimantId, Long officerId) { }

    private final JdbcTemplate jdbc;
    private final ClaimEventPublisher events;
    private final UserRepository users;

    public ClaimWorkflowService(JdbcTemplate jdbc, ClaimEventPublisher events, UserRepository users) {
        this.jdbc = jdbc;
        this.events = events;
        this.users = users;
    }

    // ------------------------------------------------------------------ claimant side

    /** Called by ClaimService right after a claim is registered (the claim row must already be flushed). */
    @Transactional
    public void onSubmitted(String claimId, UserAccount claimant) {
        history(claimId, "NONE", SUBMITTED, claimant.getUserId(), "Claim registered by claimant");
        notifyUser(ClaimEventType.CLAIM_SUBMITTED, claimId, claimant.getUserId(),
                "Claim " + claimId + " has been registered. A claims officer will pick it up shortly.", SUBMITTED);
    }

    /** Claimant answers the officer's open question; the claim goes back to UNDER_REVIEW. */
    @Transactional
    public void respondToInfoRequest(UserAccount claimant, String claimId, long requestId, InfoResponseCreate body) {
        Ctx c = ctx(claimId);
        if (c.claimantId() != claimant.getUserId()) { throw notFound(); }
        requireStatus(c, INFO_REQUESTED, "No information is being requested on this claim right now.");
        Integer open = jdbc.queryForObject(
                "SELECT COUNT(*) FROM claiminforequest r WHERE r.request_id = ? AND r.claim_id = ? "
              + "AND NOT EXISTS (SELECT 1 FROM claiminforesponse x WHERE x.request_id = r.request_id)",
                Integer.class, requestId, claimId);
        if (open == null || open == 0) { throw new ApiException(HttpStatus.CONFLICT, "This request has already been answered."); }

        jdbc.update("INSERT INTO claiminforesponse (request_id, responded_by, response_text) VALUES (?, ?, ?)",
                requestId, claimant.getUserId(), body.responseText().trim());
        move(claimId, INFO_REQUESTED, UNDER_REVIEW);
        history(claimId, INFO_REQUESTED.name(), UNDER_REVIEW, claimant.getUserId(), "Claimant provided the requested information");
        notifyUser(ClaimEventType.INFO_PROVIDED, claimId, c.officerId(),
                "The claimant has replied on claim " + claimId + ". It is back in your review queue.", UNDER_REVIEW);
    }

    // ------------------------------------------------------------------ staff side

    /** Officer takes an unassigned claim. Two officers clicking at once: only one wins, the other gets 409. */
    @Transactional
    public void pickUp(UserAccount officer, String claimId) {
        Ctx c = ctx(claimId);
        requireStatus(c, SUBMITTED, "This claim has already been picked up.");
        assignNewClaim(c, officer, officer, "Picked up by " + officer.getFullName());
    }

    @Transactional
    public void requestInfo(UserAccount actor, String claimId, InfoRequestCreate body) {
        Ctx c = ctx(claimId);
        requireHandler(c, actor);
        requireStatus(c, UNDER_REVIEW, "Information can only be requested while the claim is under review.");
        jdbc.update("INSERT INTO claiminforequest (claim_id, requested_by, request_text) VALUES (?, ?, ?)",
                claimId, actor.getUserId(), body.requestText().trim());
        move(claimId, UNDER_REVIEW, INFO_REQUESTED);
        history(claimId, UNDER_REVIEW.name(), INFO_REQUESTED, actor.getUserId(), "More information requested from the claimant");
        notifyUser(ClaimEventType.INFO_REQUESTED, claimId, c.claimantId(),
                "We need more information to progress claim " + claimId + ": " + body.requestText().trim(), INFO_REQUESTED);
    }

    @Transactional
    public void assess(UserAccount actor, String claimId, AssessmentRequest body) {
        Ctx c = ctx(claimId);
        requireHandler(c, actor);
        requireStatus(c, UNDER_REVIEW, "A claim can only be assessed while it is under review.");
        try {
            jdbc.update("INSERT INTO claimassessment (claim_id, assessed_by, assessed_amount, assessment_notes) VALUES (?, ?, ?, ?)",
                    claimId, actor.getUserId(), body.assessedAmount(), body.notes().trim());
        } catch (DuplicateKeyException e) {
            throw new ApiException(HttpStatus.CONFLICT, "This claim has already been assessed.");
        }
        move(claimId, UNDER_REVIEW, ASSESSED);
        history(claimId, UNDER_REVIEW.name(), ASSESSED, actor.getUserId(), "Assessment completed, awaiting decision");
    }

    /** Approve (amount <= assessed amount) or reject (amount is stored as 0). */
    @Transactional
    public void decide(UserAccount actor, String claimId, DecisionRequest body) {
        Ctx c = ctx(claimId);
        requireHandler(c, actor);
        requireStatus(c, ASSESSED, "A decision can only be made after the claim has been assessed.");
        BigDecimal assessed = jdbc.queryForObject(
                "SELECT assessed_amount FROM claimassessment WHERE claim_id = ?", BigDecimal.class, claimId);

        BigDecimal approved;
        ClaimStatus target;
        if (body.decision() == Decision.APPROVED) {
            approved = body.approvedAmount();
            if (approved.signum() <= 0) {
                throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Approved amount must be greater than zero.");
            }
            if (assessed != null && approved.compareTo(assessed) > 0) {
                throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,
                        "Approved amount cannot exceed the assessed amount (" + money(assessed) + ").");
            }
            target = APPROVED;
        } else {
            approved = BigDecimal.ZERO;
            target = REJECTED;
        }
        jdbc.update("INSERT INTO claimdecision (claim_id, decision, approved_amount, decision_reason, decided_by) VALUES (?, ?, ?, ?, ?)",
                claimId, body.decision().name(), approved, body.reason().trim(), actor.getUserId());
        move(claimId, ASSESSED, target);
        history(claimId, ASSESSED.name(), target, actor.getUserId(), target == APPROVED ? "Claim approved" : "Claim rejected");

        if (target == APPROVED) {
            notifyUser(ClaimEventType.CLAIM_APPROVED, claimId, c.claimantId(),
                    "Good news: claim " + claimId + " has been approved for " + money(approved) + ". Payment will follow.", APPROVED);
        } else {
            notifyUser(ClaimEventType.CLAIM_REJECTED, claimId, c.claimantId(),
                    "Claim " + claimId + " has been rejected. Reason: " + body.reason().trim(), REJECTED);
        }
    }

    /** Record the payment of an approved claim; the claim is closed as SETTLED and leaves the open exposure. */
    @Transactional
    public void settle(UserAccount actor, String claimId, SettlementRequest body) {
        Ctx c = ctx(claimId);
        requireHandler(c, actor);
        requireStatus(c, APPROVED, "Only approved claims can be settled.");
        BigDecimal approved = jdbc.queryForObject(
                "SELECT approved_amount FROM claimdecision WHERE claim_id = ?", BigDecimal.class, claimId);
        jdbc.update("INSERT INTO claimsettlement (claim_id, settled_amount, payment_reference, settled_by) VALUES (?, ?, ?, ?)",
                claimId, approved, body.paymentReference().trim(), actor.getUserId());
        move(claimId, APPROVED, SETTLED);
        history(claimId, APPROVED.name(), SETTLED, actor.getUserId(), "Payment " + body.paymentReference().trim() + " recorded, claim settled");
        notifyUser(ClaimEventType.CLAIM_SETTLED, claimId, c.claimantId(),
                "Claim " + claimId + " has been settled: " + money(approved) + " paid (ref " + body.paymentReference().trim() + ").", SETTLED);
    }

    /** Manager only: give an unassigned claim to someone, or move an open claim to another officer. */
    @Transactional
    public void reassign(UserAccount manager, String claimId, long officerId) {
        UserAccount target = users.findById(officerId)
                .filter(u -> u.getRole().isStaff())
                .orElseThrow(() -> new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Choose a claims officer."));
        Ctx c = ctx(claimId);
        if (!c.status().isOpen()) { throw new ApiException(HttpStatus.CONFLICT, "A closed claim cannot be reassigned."); }
        if (c.status() == SUBMITTED) {
            assignNewClaim(c, target, manager, "Assigned to " + target.getFullName() + " by " + manager.getFullName());
            notifyUser(ClaimEventType.CLAIM_REASSIGNED, claimId, target.getUserId(),
                    "Claim " + claimId + " has been assigned to you.", UNDER_REVIEW);
            return;
        }
        if (c.officerId() != null && c.officerId().equals(target.getUserId())) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "The claim is already assigned to " + target.getFullName() + ".");
        }
        jdbc.update("UPDATE claimassignment SET officer_id = ?, assigned_on = SYSTIMESTAMP WHERE claim_id = ?", target.getUserId(), claimId);
        jdbc.update("UPDATE claimdetails SET updated_on = SYSTIMESTAMP WHERE claim_id = ?", claimId);
        history(claimId, c.status().name(), c.status(), manager.getUserId(),
                "Reassigned to " + target.getFullName() + " by " + manager.getFullName());
        notifyUser(ClaimEventType.CLAIM_REASSIGNED, claimId, target.getUserId(),
                "Claim " + claimId + " has been reassigned to you.", c.status());
    }

    // ------------------------------------------------------------------ helpers

    /** SUBMITTED -> UNDER_REVIEW and create the assignment row (shared by pick-up and manager assign). */
    private void assignNewClaim(Ctx c, UserAccount officer, UserAccount actor, String note) {
        move(c.claimId(), SUBMITTED, UNDER_REVIEW);
        try {
            jdbc.update("INSERT INTO claimassignment (claim_id, officer_id) VALUES (?, ?)", c.claimId(), officer.getUserId());
        } catch (DuplicateKeyException e) {
            throw new ApiException(HttpStatus.CONFLICT, "This claim has already been picked up.");
        }
        history(c.claimId(), SUBMITTED.name(), UNDER_REVIEW, actor.getUserId(), note);
        notifyUser(ClaimEventType.CLAIM_PICKED_UP, c.claimId(), c.claimantId(),
                "Your claim " + c.claimId() + " is now under review by " + officer.getFullName() + ".", UNDER_REVIEW);
    }

    private Ctx ctx(String claimId) {
        List<Ctx> rows = jdbc.query(
                "SELECT c.claim_id, c.status, p.user_id, a.officer_id "
              + "FROM claimdetails c JOIN policydetails p ON p.policy_number = c.policy_number "
              + "LEFT JOIN claimassignment a ON a.claim_id = c.claim_id WHERE c.claim_id = ?",
                (rs, i) -> {
                    long officer = rs.getLong(4);
                    Long officerId = rs.wasNull() ? null : officer;
                    return new Ctx(rs.getString(1), ClaimStatus.valueOf(rs.getString(2)), rs.getLong(3), officerId);
                }, claimId);
        if (rows.isEmpty()) { throw notFound(); }
        return rows.get(0);
    }

    private void requireStatus(Ctx c, ClaimStatus expected, String message) {
        if (c.status() != expected) { throw new ApiException(HttpStatus.CONFLICT, message + " (current status: " + c.status() + ")"); }
    }

    /** Only the officer who owns the claim, or a manager, may work on it. */
    private void requireHandler(Ctx c, UserAccount actor) {
        boolean owner = c.officerId() != null && c.officerId().equals(actor.getUserId());
        if (actor.getRole() != Role.MANAGER && !owner) {
            throw new ApiException(HttpStatus.FORBIDDEN, "This claim is not assigned to you.");
        }
    }

    private void move(String claimId, ClaimStatus from, ClaimStatus to) {
        int n = jdbc.update("UPDATE claimdetails SET status = ?, updated_on = SYSTIMESTAMP WHERE claim_id = ? AND status = ?",
                to.name(), claimId, from.name());
        if (n == 0) { throw new ApiException(HttpStatus.CONFLICT, "The claim was changed by someone else. Refresh and try again."); }
    }

    private void history(String claimId, String from, ClaimStatus to, long by, String note) {
        jdbc.update("INSERT INTO claimhistory (claim_id, from_status, to_status, changed_by, note) VALUES (?, ?, ?, ?, ?)",
                claimId, from, to.name(), by, note);
    }

    private void notifyUser(ClaimEventType type, String claimId, Long userId, String message, ClaimStatus status) {
        if (userId == null) { return; }
        events.publish(new ClaimEvent(type, claimId, userId, message, status.name(), Instant.now()));
    }

    private static String money(BigDecimal amount) {
        NumberFormat f = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
        f.setMaximumFractionDigits(0);
        return f.format(amount);
    }

    private static ApiException notFound() { return new ApiException(HttpStatus.NOT_FOUND, "Claim not found."); }
}
