package com.chubb.claims.service;

import com.chubb.claims.domain.UserAccount;
import com.chubb.claims.dto.LoginRequest;
import com.chubb.claims.dto.LoginResponse;
import com.chubb.claims.repo.UserRepository;
import com.chubb.claims.security.JwtService;
import com.chubb.claims.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthService(UserRepository users, PasswordEncoder encoder, JwtService jwt) {
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    public LoginResponse login(LoginRequest req) {
        UserAccount user = users.findByUsername(req.username().trim().toLowerCase())
                .filter(u -> encoder.matches(req.password(), u.getPasswordHash()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid username or password."));
        return new LoginResponse(jwt.issue(user.getUsername(), user.getRole()), user.getUsername(), user.getFullName(), user.getRole());
    }
}
