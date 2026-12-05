package com.chubb.claims.dto;

import com.chubb.claims.domain.Decision;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/** Request bodies of the V2 claim workflow. */
public final class WorkflowRequests
{
    private WorkflowRequests() { }

    public record InfoRequestCreate(
            @NotBlank(message = "requestText is required") @Size(max = 1000) String requestText) { }

    public record InfoResponseCreate(
            @NotBlank(message = "responseText is required") @Size(max = 1000) String responseText) { }

    public record AssessmentRequest(
            @NotNull(message = "assessedAmount is required")
            @DecimalMin(value = "0.00", message = "assessedAmount cannot be negative")
            @Digits(integer = 12, fraction = 2, message = "assessedAmount has too many digits") BigDecimal assessedAmount,
            @NotBlank(message = "notes are required") @Size(max = 1000) String notes) { }

    public record DecisionRequest(
            @NotNull(message = "decision is required (APPROVED or REJECTED)") Decision decision,
            @NotNull(message = "approvedAmount is required (use 0 when rejecting)")
            @DecimalMin(value = "0.00", message = "approvedAmount cannot be negative")
            @Digits(integer = 12, fraction = 2, message = "approvedAmount has too many digits") BigDecimal approvedAmount,
            @NotBlank(message = "reason is required") @Size(max = 1000) String reason) { }

    public record SettlementRequest(
            @NotBlank(message = "paymentReference is required") @Size(max = 50) String paymentReference) { }

    public record ReassignRequest(@NotNull(message = "officerId is required") Long officerId) { }
}
