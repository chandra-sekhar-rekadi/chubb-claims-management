package com.chubb.claims.domain;

public enum ClaimStatus 
{
    SUBMITTED, UNDER_REVIEW, INFO_REQUESTED, ASSESSED, APPROVED, REJECTED, SETTLED;

    public boolean isOpen() 
    { 
    	return this != REJECTED && this != SETTLED; 
    }
}
