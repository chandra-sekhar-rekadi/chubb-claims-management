package com.chubb.claims.security;

import com.chubb.claims.web.ApiException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Requires "Authorization: Bearer <jwt>" on protected routes and exposes request attributes
 * "username" (String) and "role" (com.chubb.claims.domain.Role).
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    private final JwtService jwt;

    public AuthInterceptor(JwtService jwt) { this.jwt = jwt; }

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(req.getMethod())) 
        { 
        	return true; 
        }   // CORS preflight
        
        String header = req.getHeader("Authorization");
        
        if (header == null || !header.startsWith("Bearer ")) 
        {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        
        try 
        {
            JwtService.TokenInfo info = jwt.verify(header.substring(7));
            req.setAttribute("username", info.username());
            req.setAttribute("role", info.role());
            return true;
        } 
        catch (JwtException | IllegalArgumentException e) 
        {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid or expired token");
        }
    }
}
