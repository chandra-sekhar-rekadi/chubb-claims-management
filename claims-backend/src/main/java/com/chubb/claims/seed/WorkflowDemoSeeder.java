package com.chubb.claims.seed;

import com.chubb.claims.domain.ClaimStatus;
import com.chubb.claims.domain.Decision;
import com.chubb.claims.domain.Role;
import com.chubb.claims.domain.UserAccount;
import com.chubb.claims.dto.WorkflowRequests.*;
import com.chubb.claims.repo.UserRepository;
import com.chubb.claims.service.ClaimWorkflowService;
import java.math.BigDecimal;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * V2 demo data, runs once the app is up (after DemoDataSeeder). Safe on an existing database:
 *  1. creates the staff logins if missing: officer1 / Officer@123, officer2 / Officer@456, manager1 / Manager@123
 *  2. if no claim has ever been assigned, walks some of the demo claims through the workflow so the dashboard
 *     and the claimant's "info requested" screen have something to show.
 */
@Component
@ConditionalOnProperty(name = "app.seed-demo-data", havingValue = "true")
public class WorkflowDemoSeeder {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final ClaimWorkflowService workflow;
    private final JdbcTemplate jdbc;
    private final TransactionTemplate tx;

    public WorkflowDemoSeeder(UserRepository users, PasswordEncoder encoder, ClaimWorkflowService workflow,
                              JdbcTemplate jdbc, PlatformTransactionManager tm) {
        this.users = users;
        this.encoder = encoder;
        this.workflow = workflow;
        this.jdbc = jdbc;
        this.tx = new TransactionTemplate(tm);
    }

    @EventListener(ApplicationReadyEvent.class)
    public void seed() {
        tx.executeWithoutResult(s -> {
            staff("officer1", "Officer@123", "Priya Nair", "priya.nair@example.com", Role.OFFICER);
            staff("officer2", "Officer@456", "Karthik Reddy", "karthik.reddy@example.com", Role.OFFICER);
            staff("manager1", "Manager@123", "Meera Iyer", "meera.iyer@example.com", Role.MANAGER);
        });

        Integer assigned = jdbc.queryForObject("SELECT COUNT(*) FROM claimassignment", Integer.class);
        if (assigned != null && assigned > 0) { return; }
        UserAccount o1 = users.findByUsername("officer1").orElseThrow();
        UserAccount o2 = users.findByUsername("officer2").orElseThrow();

        // officer1: fire claim taken all the way to settlement
        run("C73015528419", () -> {
            workflow.pickUp(o1, "C73015528419");
            workflow.assess(o1, "C73015528419", new AssessmentRequest(bd(800000), "Site survey done: stock loss verified against invoices."));
            workflow.decide(o1, "C73015528419", new DecisionRequest(Decision.APPROVED, bd(750000), "Covered peril (fire); salvage value deducted."));
            workflow.settle(o1, "C73015528419", new SettlementRequest("NEFT-20261120-0042"));
        });
        // officer1: motor claim waiting for the claimant's reply (Aisha sees the question)
        run("C48213907561", () -> {
            workflow.pickUp(o1, "C48213907561");
            workflow.requestInfo(o1, "C48213907561", new InfoRequestCreate("Please share the FIR number and the name of the garage that inspected the car."));
        });
        // officer2: approved, payment still pending -> counts as 'awaiting settlement' exposure
        run("C20987146302", () -> {
            workflow.pickUp(o2, "C20987146302");
            workflow.assess(o2, "C20987146302", new AssessmentRequest(bd(110000), "Shortage of 12 cartons confirmed by the port delivery receipt."));
            workflow.decide(o2, "C20987146302", new DecisionRequest(Decision.APPROVED, bd(100000), "Within policy limits; excess applied."));
        });
        // officer2: rejected claim
        run("C65402318790", () -> {
            workflow.pickUp(o2, "C65402318790");
            workflow.assess(o2, "C65402318790", new AssessmentRequest(bd(70000), "Collision confirmed; driver licence found invalid on the loss date."));
            workflow.decide(o2, "C65402318790", new DecisionRequest(Decision.REJECTED, BigDecimal.ZERO, "Loss not covered: driver was not holding a valid licence."));
        });
        // officer2: just picked up, under review
        run("C91530274865", () -> workflow.pickUp(o2, "C91530274865"));
        // C30871625940 stays SUBMITTED so the unassigned queue is not empty
    }

    private void run(String claimId, Runnable steps) {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM claimdetails WHERE claim_id = ? AND status = ?", Integer.class,
                claimId, ClaimStatus.SUBMITTED.name());
        if (n == null || n == 0) { return; }      // claim not present or already moved: leave it alone
        tx.executeWithoutResult(s -> steps.run());
    }

    private void staff(String username, String password, String fullName, String email, Role role) {
        if (users.findByUsername(username).isEmpty()) {
            users.save(new UserAccount(username, encoder.encode(password), fullName, email, role));
        }
    }

    private static BigDecimal bd(long v) { return BigDecimal.valueOf(v); }
}
