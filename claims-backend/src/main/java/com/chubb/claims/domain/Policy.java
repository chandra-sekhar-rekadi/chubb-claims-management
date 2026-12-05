package com.chubb.claims.domain;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "policydetails")
public class Policy {

    @Id
    @Column(name = "policy_number", length = 20)
    private String policyNumber;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "policy_status", nullable = false, length = 10)
    private PolicyStatus policyStatus;

    @Column(name = "issue_date", nullable = false)
    private LocalDate issueDate;

    @Column(name = "expiry_date", nullable = false)
    private LocalDate expiryDate;

    @Column(name = "policy_holder_name", nullable = false, length = 100)
    private String policyHolderName;

    @Column(name = "lob_name", nullable = false, length = 50)
    private String lobName;

    @Column(name = "product_name", nullable = false, length = 100)
    private String productName;

    protected Policy() { }

    public Policy(String policyNumber, Long userId, PolicyStatus policyStatus, LocalDate issueDate, LocalDate expiryDate,
                  String policyHolderName, String lobName, String productName) {
        this.policyNumber = policyNumber;
        this.userId = userId;
        this.policyStatus = policyStatus;
        this.issueDate = issueDate;
        this.expiryDate = expiryDate;
        this.policyHolderName = policyHolderName;
        this.lobName = lobName;
        this.productName = productName;
    }

    public String getPolicyNumber()
    { 
    	return policyNumber; 
    }
    public Long getUserId() 
    { 
    	return userId; 
    }
    public PolicyStatus getPolicyStatus() 
    {
    	return policyStatus; 
    }
    public LocalDate getIssueDate() 
    { 
    	return issueDate; 
    }
    public LocalDate getExpiryDate()
    { 
    	return expiryDate; 
    }
    public String getPolicyHolderName() 
    { 
    	return policyHolderName; 
    }
    public String getLobName()
    { 
    	return lobName; 
    }
    public String getProductName() 
    { 
    	return productName; 
    }
}
