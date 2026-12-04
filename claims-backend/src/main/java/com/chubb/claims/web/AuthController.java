package com.chubb.claims.web;

import com.chubb.claims.dto.LoginRequest;
import com.chubb.claims.dto.LoginResponse;
import com.chubb.claims.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService auth;

    public AuthController(AuthService auth) { this.auth = auth; }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest req) { return auth.login(req); }
}
