package com.chubb.claims.web;

import com.chubb.claims.domain.Role;
import com.chubb.claims.domain.UserAccount;
import com.chubb.claims.dto.WorkflowRequests.InfoResponseCreate;
import com.chubb.claims.dto.WorkflowViews.ClaimDetailView;
import com.chubb.claims.security.RoleGuard;
import com.chubb.claims.service.ClaimQueryService;
import com.chubb.claims.service.ClaimWorkflowService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

/** Claimant: track one claim (timeline, decision) and answer the officer's questions. */
@RestController
@RequestMapping("/api/claims/{claimId}")
public class ClaimTrackingController {

    private final ClaimQueryService query;
    private final ClaimWorkflowService workflow;
    private final CurrentUser current;

    public ClaimTrackingController(ClaimQueryService query, ClaimWorkflowService workflow, CurrentUser current) {
        this.query = query;
        this.workflow = workflow;
        this.current = current;
    }

    @GetMapping
    public ClaimDetailView track(@RequestAttribute("username") String username, @PathVariable String claimId) {
        return query.claimantDetail(current.of(username), claimId);
    }

    @PostMapping("/info-requests/{requestId}/response")
    public ClaimDetailView respond(@RequestAttribute("username") String username, @RequestAttribute("role") Role role,
                                   @PathVariable String claimId, @PathVariable long requestId,
                                   @Valid @RequestBody InfoResponseCreate body) {
        RoleGuard.require(role, Role.CLAIMANT);
        UserAccount user = current.of(username);
        workflow.respondToInfoRequest(user, claimId, requestId, body);
        return query.claimantDetail(user, claimId);
    }
}
