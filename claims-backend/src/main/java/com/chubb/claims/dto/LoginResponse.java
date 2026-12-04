package com.chubb.claims.dto;

public record LoginResponse(String token, String username, String fullName) { }
