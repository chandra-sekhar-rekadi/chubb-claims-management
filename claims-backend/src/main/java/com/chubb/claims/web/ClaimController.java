package com.chubb.claims.web;

import com.chubb.claims.dto.ClaimRequest;
import com.chubb.claims.dto.ClaimResponse;
import com.chubb.claims.service.ClaimService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/claims")
public class ClaimController {

    private final ClaimService claims;

    public ClaimController(ClaimService claims) { this.claims = claims; }

    @GetMapping
    public List<ClaimResponse> list(@RequestAttribute("username") String username) { return claims.forUser(username); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClaimResponse register(@RequestAttribute("username") String username, @Valid @RequestBody ClaimRequest req) {
        return claims.register(username, req);
    }
}
