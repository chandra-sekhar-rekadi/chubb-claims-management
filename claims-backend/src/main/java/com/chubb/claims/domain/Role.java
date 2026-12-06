package com.chubb.claims.domain;

public enum Role {
    CLAIMANT, OFFICER, MANAGER;

    public boolean isStaff() { return this != CLAIMANT; }
}
