package com.chubb.claims.dto;

import com.chubb.claims.domain.Role;

public record LoginResponse(String token, String username, String fullName, Role role) { }
