package com.chubb.claims.dto;

import com.chubb.claims.domain.Claim;
import com.chubb.claims.domain.ClaimStatus;
import com.chubb.claims.domain.NatureOfLoss;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record ClaimResponse(String claimId, String policyNumber, LocalDate lossDate, String lossTime,
                            NatureOfLoss natureOfLoss, String lossLocation, String remarks, String contactNumber,
                            BigDecimal approxLossAmount, LocalDateTime createdOn,
                            ClaimStatus status, LocalDateTime updatedOn) 
{
    public static ClaimResponse from(Claim c) 
    {
        return new ClaimResponse(c.getClaimId(), c.getPolicyNumber(), c.getLossDate(), c.getLossTime(),
                c.getNatureOfLoss(), c.getLossLocation(), c.getRemarks(), c.getContactNumber(),
                c.getApproxLossAmount(), c.getCreatedOn(), c.getStatus(), c.getUpdatedOn());
    }
}
