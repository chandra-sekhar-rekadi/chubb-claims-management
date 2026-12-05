package com.chubb.claims.service;

import com.chubb.claims.domain.*;
import com.chubb.claims.dto.ClaimResponse;
import com.chubb.claims.dto.PolicyResponse;
import com.chubb.claims.dto.WorkflowViews.*;
import com.chubb.claims.repo.ClaimRepository;
import com.chubb.claims.repo.PolicyRepository;
import com.chubb.claims.repo.UserRepository;
import com.chubb.claims.web.ApiException;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Read side of the workflow: staff queue, claim detail/timeline, and the team / liability dashboard. */
@Service
@Transactional(readOnly = true)
public class ClaimQueryService {

    public enum Scope { UNASSIGNED, MINE, ALL }

    /**
     * Liability on one claim, by lifecycle stage: before assessment we only know the claimant's estimate; after the
     * assessment it is the assessed amount; after approval it is the approved amount; closed claims carry none.
     */
    private static final String EXPOSURE_CASE =
            "CASE c.status WHEN 'APPROVED' THEN d.approved_amount WHEN 'ASSESSED' THEN s.assessed_amount "
          + "WHEN 'SETTLED' THEN 0 WHEN 'REJECTED' THEN 0 ELSE c.approx_loss_amount END";

    private static final String JOINS =
            " FROM claimdetails c JOIN policydetails p ON p.policy_number = c.policy_number "
          + "LEFT JOIN claimassignment a ON a.claim_id = c.claim_id "
          + "LEFT JOIN userdetails u ON u.user_id = a.officer_id "
          + "LEFT JOIN claimassessment s ON s.claim_id = c.claim_id "
          + "LEFT JOIN claimdecision d ON d.claim_id = c.claim_id ";

    private final JdbcTemplate jdbc;
    private final ClaimRepository claims;
    private final PolicyRepository policies;
    private final UserRepository users;

    public ClaimQueryService(JdbcTemplate jdbc, ClaimRepository claims, PolicyRepository policies, UserRepository users) {
        this.jdbc = jdbc;
        this.claims = claims;
        this.policies = policies;
        this.users = users;
    }

    // ------------------------------------------------------------------ staff queue

    public List<StaffClaimRow> staffClaims(UserAccount actor, Scope scope, ClaimStatus status) {
        StringBuilder sql = new StringBuilder(
                "SELECT c.claim_id, c.policy_number, p.policy_holder_name, p.lob_name, c.nature_of_loss, c.loss_date, "
              + "c.approx_loss_amount, c.status, a.officer_id, u.full_name, c.created_on, " + EXPOSURE_CASE + " AS exposure")
                .append(JOINS).append("WHERE 1 = 1 ");
        List<Object> args = new ArrayList<>();
        switch (scope) {
            case UNASSIGNED -> sql.append("AND c.status = 'SUBMITTED' AND a.officer_id IS NULL ");
            case MINE -> { sql.append("AND a.officer_id = ? "); args.add(actor.getUserId()); }
            case ALL -> { }
        }
        if (status != null) { sql.append("AND c.status = ? "); args.add(status.name()); }
        sql.append(scope == Scope.UNASSIGNED ? "ORDER BY c.created_on ASC" : "ORDER BY c.updated_on DESC");

        LocalDate today = LocalDate.now();
        return jdbc.query(sql.toString(), (rs, i) -> {
            long officer = rs.getLong(9);
            Long officerId = rs.wasNull() ? null : officer;
            LocalDateTime created = ts(rs.getTimestamp(11));
            return new StaffClaimRow(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4),
                    NatureOfLoss.valueOf(rs.getString(5)), rs.getDate(6).toLocalDate(), rs.getBigDecimal(7),
                    ClaimStatus.valueOf(rs.getString(8)), officerId, rs.getString(10), created,
                    ChronoUnit.DAYS.between(created.toLocalDate(), today), nz(rs.getBigDecimal(12)));
        }, args.toArray());
    }

    public List<OfficerView> officers() {
        return jdbc.query("SELECT user_id, full_name, role FROM userdetails WHERE role IN ('OFFICER', 'MANAGER') ORDER BY full_name",
                (rs, i) -> new OfficerView(rs.getLong(1), rs.getString(2), Role.valueOf(rs.getString(3))));
    }

    // ------------------------------------------------------------------ claim detail

    /** Claimant view: only their own claims; the internal assessment is hidden. */
    public ClaimDetailView claimantDetail(UserAccount claimant, String claimId) {
        Integer mine = jdbc.queryForObject(
                "SELECT COUNT(*) FROM claimdetails c JOIN policydetails p ON p.policy_number = c.policy_number "
              + "WHERE c.claim_id = ? AND p.user_id = ?", Integer.class, claimId, claimant.getUserId());
        if (mine == null || mine == 0) { throw new ApiException(HttpStatus.NOT_FOUND, "Claim not found."); }
        return detail(claimId, claimant, false);
    }

    public ClaimDetailView staffDetail(UserAccount staff, String claimId) {
        return detail(claimId, staff, true);
    }

    private ClaimDetailView detail(String claimId, UserAccount actor, boolean internal) {
        Claim claim = claims.findById(claimId).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Claim not found."));
        Policy policy = policies.findById(claim.getPolicyNumber()).orElseThrow();
        String claimantName = users.findById(policy.getUserId()).map(UserAccount::getFullName).orElse(policy.getPolicyHolderName());

        Long officerId = null;
        String officerName = null;
        List<Object[]> assigned = jdbc.query(
                "SELECT a.officer_id, u.full_name FROM claimassignment a JOIN userdetails u ON u.user_id = a.officer_id WHERE a.claim_id = ?",
                (rs, i) -> new Object[] { rs.getLong(1), rs.getString(2) }, claimId);
        if (!assigned.isEmpty()) { officerId = (Long) assigned.get(0)[0]; officerName = (String) assigned.get(0)[1]; }

        List<TimelineEntry> timeline = jdbc.query(
                "SELECT h.from_status, h.to_status, h.note, u.full_name, h.changed_on FROM claimhistory h "
              + "JOIN userdetails u ON u.user_id = h.changed_by WHERE h.claim_id = ? ORDER BY h.changed_on, h.history_id",
                (rs, i) -> new TimelineEntry(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4), ts(rs.getTimestamp(5))),
                claimId);

        List<InfoRequestView> infoRequests = jdbc.query(
                "SELECT r.request_id, r.request_text, ru.full_name, r.requested_on, x.response_text, x.responded_on "
              + "FROM claiminforequest r JOIN userdetails ru ON ru.user_id = r.requested_by "
              + "LEFT JOIN claiminforesponse x ON x.request_id = r.request_id WHERE r.claim_id = ? ORDER BY r.requested_on, r.request_id",
                (rs, i) -> new InfoRequestView(rs.getLong(1), rs.getString(2), rs.getString(3), ts(rs.getTimestamp(4)),
                        rs.getString(5), rs.getTimestamp(6) == null ? null : ts(rs.getTimestamp(6))), claimId);

        AssessmentView assessment = internal ? one(
                "SELECT s.assessed_amount, s.assessment_notes, u.full_name, s.assessed_on FROM claimassessment s "
              + "JOIN userdetails u ON u.user_id = s.assessed_by WHERE s.claim_id = ?",
                (rs, i) -> new AssessmentView(rs.getBigDecimal(1), rs.getString(2), rs.getString(3), ts(rs.getTimestamp(4))), claimId) : null;

        DecisionView decision = one(
                "SELECT d.decision, d.approved_amount, d.decision_reason, u.full_name, d.decided_on FROM claimdecision d "
              + "JOIN userdetails u ON u.user_id = d.decided_by WHERE d.claim_id = ?",
                (rs, i) -> new DecisionView(rs.getString(1), rs.getBigDecimal(2), rs.getString(3), rs.getString(4), ts(rs.getTimestamp(5))), claimId);

        SettlementView settlement = one(
                "SELECT s.settled_amount, s.payment_reference, u.full_name, s.settled_on FROM claimsettlement s "
              + "JOIN userdetails u ON u.user_id = s.settled_by WHERE s.claim_id = ?",
                (rs, i) -> new SettlementView(rs.getBigDecimal(1), rs.getString(2), rs.getString(3), ts(rs.getTimestamp(4))), claimId);

        return new ClaimDetailView(ClaimResponse.from(claim), PolicyResponse.from(policy), claimantName, officerId, officerName,
                timeline, infoRequests, assessment, decision, settlement, actions(claim.getStatus(), officerId, actor));
    }

    /** Which buttons the UI should offer this person on this claim. */
    private List<String> actions(ClaimStatus status, Long officerId, UserAccount actor) {
        List<String> out = new ArrayList<>();
        if (!actor.getRole().isStaff()) {
            if (status == ClaimStatus.INFO_REQUESTED) { out.add("RESPOND_INFO"); }
            return out;
        }
        boolean manager = actor.getRole() == Role.MANAGER;
        boolean handler = manager || (officerId != null && officerId.equals(actor.getUserId()));
        if (status == ClaimStatus.SUBMITTED) { out.add("PICK_UP"); }
        if (handler) {
            switch (status) {
                case UNDER_REVIEW -> { out.add("REQUEST_INFO"); out.add("ASSESS"); }
                case ASSESSED -> out.add("DECIDE");
                case APPROVED -> out.add("SETTLE");
                default -> { }
            }
        }
        if (manager && status.isOpen()) { out.add("REASSIGN"); }
        return out;
    }

    // ------------------------------------------------------------------ dashboard

    public DashboardView dashboard(UserAccount actor) {
        // claims per status (all statuses listed, zero-filled) with the liability they carry
        Map<String, long[]> counts = new LinkedHashMap<>();
        Map<String, BigDecimal> exposureByStatus = new HashMap<>();
        for (ClaimStatus s : ClaimStatus.values()) { counts.put(s.name(), new long[1]); }
        jdbc.query("SELECT c.status, COUNT(*), NVL(SUM(" + EXPOSURE_CASE + "), 0)" + JOINS + "GROUP BY c.status", rs -> {
            counts.get(rs.getString(1))[0] = rs.getLong(2);
            exposureByStatus.put(rs.getString(1), rs.getBigDecimal(3));
        });
        List<StatusCount> byStatus = new ArrayList<>();
        long total = 0, open = 0, closed = 0;
        BigDecimal openExposure = BigDecimal.ZERO;
        for (ClaimStatus s : ClaimStatus.values()) {
            long n = counts.get(s.name())[0];
            BigDecimal exp = exposureByStatus.getOrDefault(s.name(), BigDecimal.ZERO);
            byStatus.add(new StatusCount(s.name(), n, exp));
            total += n;
            if (s.isOpen()) { open += n; openExposure = openExposure.add(exp); } else { closed += n; }
        }
        BigDecimal settled = nz(jdbc.queryForObject("SELECT NVL(SUM(settled_amount), 0) FROM claimsettlement", BigDecimal.class));
        Exposure exposure = new Exposure(openExposure, exposureByStatus.getOrDefault("APPROVED", BigDecimal.ZERO), settled);

        List<Slice> byLob = slices("p.lob_name");
        List<Slice> byNature = slices("c.nature_of_loss");

        List<OfficerPerformance> team = jdbc.query(
                "SELECT u.user_id, u.full_name, COUNT(a.claim_id), "
              + "NVL(SUM(CASE WHEN c.status IN ('UNDER_REVIEW','ASSESSED','APPROVED') THEN 1 ELSE 0 END), 0), "
              + "NVL(SUM(CASE WHEN c.status = 'INFO_REQUESTED' THEN 1 ELSE 0 END), 0), "
              + "NVL(SUM(CASE WHEN c.status IN ('SETTLED','REJECTED') THEN 1 ELSE 0 END), 0), "
              + "NVL(SUM(CASE WHEN c.status = 'SETTLED' THEN 1 ELSE 0 END), 0), "
              + "NVL(SUM(CASE WHEN c.status = 'REJECTED' THEN 1 ELSE 0 END), 0), "
              + "NVL(SUM(" + EXPOSURE_CASE + "), 0), "
              + "AVG(CASE WHEN d.decided_on IS NOT NULL THEN CAST(d.decided_on AS DATE) - CAST(a.assigned_on AS DATE) END) "
              + "FROM userdetails u LEFT JOIN claimassignment a ON a.officer_id = u.user_id "
              + "LEFT JOIN claimdetails c ON c.claim_id = a.claim_id "
              + "LEFT JOIN claimassessment s ON s.claim_id = c.claim_id "
              + "LEFT JOIN claimdecision d ON d.claim_id = c.claim_id "
              + "WHERE u.role = 'OFFICER' OR a.claim_id IS NOT NULL GROUP BY u.user_id, u.full_name ORDER BY u.full_name",
                (rs, i) -> {
                    double avg = rs.getDouble(10);
                    Double avgDays = rs.wasNull() ? null : Math.round(avg * 10.0) / 10.0;
                    return new OfficerPerformance(rs.getLong(1), rs.getString(2), rs.getLong(3), rs.getLong(4), rs.getLong(5),
                            rs.getLong(6), rs.getLong(7), rs.getLong(8), nz(rs.getBigDecimal(9)), avgDays);
                });
        OfficerPerformance mine = team.stream().filter(t -> t.userId() == actor.getUserId()).findFirst().orElse(null);

        // age of OPEN claims since registration
        long[] ag = new long[3];
        jdbc.query("SELECT TRUNC(SYSDATE) - TRUNC(CAST(created_on AS DATE)) FROM claimdetails WHERE status NOT IN ('SETTLED','REJECTED')", rs -> {
            long days = rs.getLong(1);
            ag[days <= 2 ? 0 : days <= 7 ? 1 : 2]++;
        });

        return new DashboardView(new Totals(total, counts.get("SUBMITTED")[0], open, closed), byStatus, exposure,
                byLob, byNature, team, mine, new Aging(ag[0], ag[1], ag[2]));
    }

    /** Open claims grouped by a column: how many, and how much liability. */
    private List<Slice> slices(String column) {
        return jdbc.query("SELECT " + column + ", COUNT(*), NVL(SUM(" + EXPOSURE_CASE + "), 0)" + JOINS
                        + "WHERE c.status NOT IN ('SETTLED','REJECTED') GROUP BY " + column + " ORDER BY 3 DESC",
                (rs, i) -> new Slice(rs.getString(1), rs.getLong(2), rs.getBigDecimal(3)));
    }

    // ------------------------------------------------------------------ small helpers

    private <T> T one(String sql, RowMapper<T> mapper, Object... args) {
        List<T> rows = jdbc.query(sql, mapper, args);
        return rows.isEmpty() ? null : rows.get(0);
    }

    private static LocalDateTime ts(Timestamp t) { return t.toLocalDateTime(); }

    private static BigDecimal nz(BigDecimal v) { return v == null ? BigDecimal.ZERO : v; }
}
