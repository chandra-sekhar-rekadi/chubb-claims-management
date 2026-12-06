package com.chubb.claims.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "claimdetails")
public class Claim {

    @Id
    @Column(name = "claim_id", length = 12)
    private String claimId;

    @Column(name = "policy_number", nullable = false, length = 20)
    private String policyNumber;

    @Column(name = "loss_date", nullable = false)
    private LocalDate lossDate;

    @Column(name = "loss_time", nullable = false, length = 5)
    private String lossTime;

    @Enumerated(EnumType.STRING)
    @Column(name = "nature_of_loss", nullable = false, length = 20)
    private NatureOfLoss natureOfLoss;

    @Column(name = "loss_location", nullable = false, length = 200)
    private String lossLocation;

    @Column(name = "remarks", nullable = false, length = 1000)
    private String remarks;

    @Column(name = "contact_number", nullable = false, length = 15)
    private String contactNumber;

    @Column(name = "approx_loss_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal approxLossAmount;

    @Column(name = "created_on", nullable = false)
    private LocalDateTime createdOn;

    /** V2 lifecycle status. Changed only by the workflow service (plain SQL), never through this entity. */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20, updatable = false)
    private ClaimStatus status = ClaimStatus.SUBMITTED;

    @Column(name = "updated_on", nullable = false, updatable = false)
    private LocalDateTime updatedOn;

    protected Claim() { }

    public Claim(String claimId, String policyNumber, LocalDate lossDate, String lossTime, NatureOfLoss natureOfLoss,
                 String lossLocation, String remarks, String contactNumber, BigDecimal approxLossAmount,
                 LocalDateTime createdOn) {
        this.claimId = claimId;
        this.policyNumber = policyNumber;
        this.lossDate = lossDate;
        this.lossTime = lossTime;
        this.natureOfLoss = natureOfLoss;
        this.lossLocation = lossLocation;
        this.remarks = remarks;
        this.contactNumber = contactNumber;
        this.approxLossAmount = approxLossAmount;
        this.createdOn = createdOn;
        this.updatedOn = createdOn;
    }

    public String getClaimId() 
    {
    	return claimId; 
    }
    public String getPolicyNumber() 
    {
    	return policyNumber; 
    }
    public LocalDate getLossDate() 
    { 
    	return lossDate; 
    }
    public String getLossTime()
    { 
    	return lossTime;
    }
    public NatureOfLoss getNatureOfLoss() 
    { 
    	return natureOfLoss; 
    }
    public String getLossLocation() 
    {
    	return lossLocation; 
    }
    public String getRemarks() 
    {
    	return remarks; 
    }
    public String getContactNumber() 
    {
    	return contactNumber; 
    }
    public BigDecimal getApproxLossAmount() 
    { 
    	return approxLossAmount; 
    }
    public LocalDateTime getCreatedOn()
    {
    	return createdOn; 
    }
    public ClaimStatus getStatus() 
    {
    	return status; 
    }
    public LocalDateTime getUpdatedOn() 
    { 
    	return updatedOn; 
    }
}
