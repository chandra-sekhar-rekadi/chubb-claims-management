package com.chubb.claims.service;

import com.chubb.claims.dto.PolicyResponse;
import com.chubb.claims.repo.PolicyRepository;
import com.chubb.claims.repo.UserRepository;
import com.chubb.claims.web.ApiException;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PolicyService {

    private final PolicyRepository policies;
    private final UserRepository users;

    public PolicyService(PolicyRepository policies, UserRepository users) {
        this.policies = policies;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<PolicyResponse> forUser(String username) {
        Long userId = users.findByUsername(username)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Unknown user")).getUserId();
        return policies.findByUserIdOrderByPolicyNumber(userId).stream().map(PolicyResponse::from).toList();
    }
}
