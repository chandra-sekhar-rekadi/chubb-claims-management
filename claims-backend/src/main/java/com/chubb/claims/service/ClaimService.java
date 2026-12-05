package com.chubb.claims.service;

import com.chubb.claims.domain.Claim;
import com.chubb.claims.domain.Policy;
import com.chubb.claims.domain.PolicyStatus;
import com.chubb.claims.domain.UserAccount;
import com.chubb.claims.dto.ClaimRequest;
import com.chubb.claims.dto.ClaimResponse;
import com.chubb.claims.repo.ClaimRepository;
import com.chubb.claims.repo.PolicyRepository;
import com.chubb.claims.repo.UserRepository;
import com.chubb.claims.web.ApiException;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClaimService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final ClaimRepository claims;
    private final PolicyRepository policies;
    private final UserRepository users;
    private final ClaimWorkflowService workflow;

    public ClaimService(ClaimRepository claims, PolicyRepository policies, UserRepository users, ClaimWorkflowService workflow) {
        this.claims = claims;
        this.policies = policies;
        this.users = users;
        this.workflow = workflow;
    }

    @Transactional(readOnly = true)
    public List<ClaimResponse> forUser(String username) {
        return claims.findAllForUser(user(username).getUserId()).stream().map(ClaimResponse::from).toList();
    }

    @Transactional
    public ClaimResponse register(String username, ClaimRequest req) {
        UserAccount user = user(username);
        Policy policy = policies.findByPolicyNumberAndUserId(req.policyNumber().trim(), user.getUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Policy not found for this user."));

        LocalDate today = LocalDate.now();
        if (policy.getPolicyStatus() != PolicyStatus.ACTIVE || policy.getExpiryDate().isBefore(today)) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Claims can only be registered on active policies.");
        }
        if (req.lossDate().isAfter(today)) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Loss date cannot be in the future.");
        }
        if (req.lossDate().isBefore(policy.getIssueDate()) || req.lossDate().isAfter(policy.getExpiryDate())) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Loss date must fall within the policy period (" + policy.getIssueDate() + " to " + policy.getExpiryDate() + ").");
        }

        Claim claim = new Claim(newClaimId(), policy.getPolicyNumber(), req.lossDate(), req.lossTime(),
                req.natureOfLoss(), req.lossLocation().trim(), req.remarks().trim(), req.contactNumber(),
                req.approxLossAmount(), LocalDateTime.now());
        // flush: the history/notification rows (plain SQL) have a foreign key to this claim
        Claim saved = claims.saveAndFlush(claim);
        workflow.onSubmitted(saved.getClaimId(), user);
        return ClaimResponse.from(saved);
    }

    private UserAccount user(String username) {
        return users.findByUsername(username).orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Unknown user"));
    }

    /** 'C' followed by 11 random digits (12 characters in total), unique in claimdetails. */
    private String newClaimId() {
        String id;
        do {
            StringBuilder sb = new StringBuilder("C");
            for (int i = 0; i < 11; i++) { sb.append(RANDOM.nextInt(10)); }
            id = sb.toString();
        } while (claims.existsById(id));
        return id;
    }
}
