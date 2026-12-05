package com.chubb.claims.domain;

/**
 * SUBMITTED -> UNDER_REVIEW (pick-up) <-> INFO_REQUESTED (officer asks, claimant answers)
 * UNDER_REVIEW -> ASSESSED -> APPROVED -> SETTLED ; ASSESSED -> REJECTED
 */
public enum ClaimStatus {
    SUBMITTED, UNDER_REVIEW, INFO_REQUESTED, ASSESSED, APPROVED, REJECTED, SETTLED;

    /** Open claims count towards workload and outstanding liability exposure. */
    public boolean isOpen() { return this != REJECTED && this != SETTLED; }
}
