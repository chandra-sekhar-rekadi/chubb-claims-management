package com.chubb.claims.domain;

/** CLAIMANT = customer using the portal; OFFICER = claims staff; MANAGER = staff who can also (re)assign claims. */
public enum Role {
    CLAIMANT, OFFICER, MANAGER;

    public boolean isStaff() { return this != CLAIMANT; }
}
