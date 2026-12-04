package com.chubb.claims.web;

import com.chubb.claims.dto.PolicyResponse;
import com.chubb.claims.service.PolicyService;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/policies")
public class PolicyController {

    private final PolicyService policies;

    public PolicyController(PolicyService policies) { this.policies = policies; }

    @GetMapping
    public List<PolicyResponse> list(@RequestAttribute("username") String username) { return policies.forUser(username); }
}
