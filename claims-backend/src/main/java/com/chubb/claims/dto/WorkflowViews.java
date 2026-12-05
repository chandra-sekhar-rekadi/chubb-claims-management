package com.chubb.claims.dto;

import com.chubb.claims.domain.ClaimStatus;
import com.chubb.claims.domain.NatureOfLoss;
import com.chubb.claims.domain.Role;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Response shapes of the V2 claim workflow. */
public final class WorkflowViews {
    private WorkflowViews() { }

    /** One row of the staff claim queue / all-claims grid. exposure = what the company stands to pay on this open claim. */
    public record StaffClaimRow(String claimId, String policyNumber, String policyHolderName, String lobName,
                                NatureOfLoss natureOfLoss, LocalDate lossDate, BigDecimal approxLossAmount,
                                ClaimStatus status, Long assignedOfficerId, String assignedOfficerName,
                                LocalDateTime createdOn, long ageDays, BigDecimal exposure) { }

    public record TimelineEntry(String fromStatus, String toStatus, String note, String changedByName, LocalDateTime changedOn) { }

    public record InfoRequestView(long requestId, String requestText, String requestedByName, LocalDateTime requestedOn,
                                  String responseText, LocalDateTime respondedOn) { }

    public record AssessmentView(BigDecimal assessedAmount, String notes, String assessedByName, LocalDateTime assessedOn) { }

    public record DecisionView(String decision, BigDecimal approvedAmount, String reason, String decidedByName, LocalDateTime decidedOn) { }

    public record SettlementView(BigDecimal settledAmount, String paymentReference, String settledByName, LocalDateTime settledOn) { }

    /**
     * Everything about one claim. Used by the claimant tracking page (assessment is null there: internal) and by the
     * staff review page. allowedActions tells the UI which buttons to show:
     * PICK_UP, REQUEST_INFO, ASSESS, DECIDE, SETTLE, REASSIGN (staff) and RESPOND_INFO (claimant).
     */
    public record ClaimDetailView(ClaimResponse claim, PolicyResponse policy, String claimantName,
                                  Long assignedOfficerId, String assignedOfficerName,
                                  List<TimelineEntry> timeline, List<InfoRequestView> infoRequests,
                                  AssessmentView assessment, DecisionView decision, SettlementView settlement,
                                  List<String> allowedActions) { }

    public record NotificationItem(long id, String claimId, String message, boolean read, LocalDateTime createdOn) { }

    public record NotificationsView(long unread, List<NotificationItem> items) { }

    public record OfficerView(long userId, String fullName, Role role) { }

    // ---- manager / team dashboard ----
    public record Totals(long totalClaims, long unassigned, long open, long closed) { }
    public record StatusCount(String status, long count, BigDecimal exposure) { }
    /** openExposure = liability on all open claims; approvedAwaitingSettlement = approved but not yet paid. */
    public record Exposure(BigDecimal openExposure, BigDecimal approvedAwaitingSettlement, BigDecimal settledToDate) { }
    public record Slice(String label, long count, BigDecimal exposure) { }
    public record OfficerPerformance(long userId, String fullName, long assigned, long inProgress, long awaitingInfo,
                                     long closed, long settled, long rejected, BigDecimal openExposure,
                                     Double avgDaysToDecision) { }
    public record Aging(long upTo2Days, long from3To7Days, long over7Days) { }

    public record DashboardView(Totals totals, List<StatusCount> byStatus, Exposure exposure,
                                List<Slice> exposureByLob, List<Slice> exposureByNature,
                                List<OfficerPerformance> team, OfficerPerformance mine, Aging aging) { }
}
