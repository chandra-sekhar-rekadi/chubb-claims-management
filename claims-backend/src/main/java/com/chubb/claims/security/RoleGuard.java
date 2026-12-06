package com.chubb.claims.security;

import com.chubb.claims.domain.Role;
import com.chubb.claims.web.ApiException;
import org.springframework.http.HttpStatus;

public final class RoleGuard {
    private RoleGuard() { }

    public static void require(Role actual, Role... allowed) {
        for (Role r : allowed) 
        {
            if (r == actual) 
            { 
            	return; 
            }
        }
        throw new ApiException(HttpStatus.FORBIDDEN, "Your role is not allowed to do this.");
    }
}
