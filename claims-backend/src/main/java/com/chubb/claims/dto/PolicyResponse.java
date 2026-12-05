package com.chubb.claims.dto;

import com.chubb.claims.domain.Policy;
import com.chubb.claims.domain.PolicyStatus;
import java.time.LocalDate;

public record PolicyResponse(String policyNumber, PolicyStatus policyStatus, LocalDate issueDate, LocalDate expiryDate,
                             String policyHolderName, String lobName, String productName) 
{
    public static PolicyResponse from(Policy p) 
    {
        return new PolicyResponse(p.getPolicyNumber(), p.getPolicyStatus(), p.getIssueDate(), p.getExpiryDate(),
                p.getPolicyHolderName(), p.getLobName(), p.getProductName());
    }
}
