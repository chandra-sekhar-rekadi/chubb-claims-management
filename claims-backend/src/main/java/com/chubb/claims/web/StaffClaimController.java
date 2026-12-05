package com.chubb.claims.web;

import com.chubb.claims.domain.ClaimStatus;
import com.chubb.claims.domain.Role;
import com.chubb.claims.domain.UserAccount;
import com.chubb.claims.dto.WorkflowRequests.*;
import com.chubb.claims.dto.WorkflowViews.*;
import com.chubb.claims.security.RoleGuard;
import com.chubb.claims.service.ClaimQueryService;
import com.chubb.claims.service.ClaimQueryService.Scope;
import com.chubb.claims.service.ClaimWorkflowService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.*;

/** Claims staff (OFFICER / MANAGER): queue, review, assess, decide, settle, reassign, dashboard. */
@RestController
@RequestMapping("/api/staff")
public class StaffClaimController {

    private final ClaimQueryService query;
    private final ClaimWorkflowService workflow;
    private final CurrentUser current;

    public StaffClaimController(ClaimQueryService query, ClaimWorkflowService workflow, CurrentUser current) {
        this.query = query;
        this.workflow = workflow;
        this.current = current;
    }

    private UserAccount staff(String username, Role role) {
        RoleGuard.require(role, Role.OFFICER, Role.MANAGER);
        return current.of(username);
    }

    @GetMapping("/dashboard")
    public DashboardView dashboard(@RequestAttribute("username") String u, @RequestAttribute("role") Role role) {
        return query.dashboard(staff(u, role));
    }

    @GetMapping("/officers")
    public List<OfficerView> officers(@RequestAttribute("username") String u, @RequestAttribute("role") Role role) {
        staff(u, role);
        return query.officers();
    }

    /** scope = UNASSIGNED (queue to pick from) | MINE | ALL ; optional status filter. */
    @GetMapping("/claims")
    public List<StaffClaimRow> claims(@RequestAttribute("username") String u, @RequestAttribute("role") Role role,
                                      @RequestParam(defaultValue = "ALL") Scope scope,
                                      @RequestParam(required = false) ClaimStatus status) {
        return query.staffClaims(staff(u, role), scope, status);
    }

    @GetMapping("/claims/{claimId}")
    public ClaimDetailView detail(@RequestAttribute("username") String u, @RequestAttribute("role") Role role,
                                  @PathVariable String claimId) {
        return query.staffDetail(staff(u, role), claimId);
    }

    @PostMapping("/claims/{claimId}/pickup")
    public ClaimDetailView pickUp(@RequestAttribute("username") String u, @RequestAttribute("role") Role role,
                                  @PathVariable String claimId) {
        UserAccount me = staff(u, role);
        workflow.pickUp(me, claimId);
        return query.staffDetail(me, claimId);
    }

    @PostMapping("/claims/{claimId}/request-info")
    public ClaimDetailView requestInfo(@RequestAttribute("username") String u, @RequestAttribute("role") Role role,
                                       @PathVariable String claimId, @Valid @RequestBody InfoRequestCreate body) {
        UserAccount me = staff(u, role);
        workflow.requestInfo(me, claimId, body);
        return query.staffDetail(me, claimId);
    }

    @PostMapping("/claims/{claimId}/assessment")
    public ClaimDetailView assess(@RequestAttribute("username") String u, @RequestAttribute("role") Role role,
                                  @PathVariable String claimId, @Valid @RequestBody AssessmentRequest body) {
        UserAccount me = staff(u, role);
        workflow.assess(me, claimId, body);
        return query.staffDetail(me, claimId);
    }

    @PostMapping("/claims/{claimId}/decision")
    public ClaimDetailView decide(@RequestAttribute("username") String u, @RequestAttribute("role") Role role,
                                  @PathVariable String claimId, @Valid @RequestBody DecisionRequest body) {
        UserAccount me = staff(u, role);
        workflow.decide(me, claimId, body);
        return query.staffDetail(me, claimId);
    }

    @PostMapping("/claims/{claimId}/settlement")
    public ClaimDetailView settle(@RequestAttribute("username") String u, @RequestAttribute("role") Role role,
                                  @PathVariable String claimId, @Valid @RequestBody SettlementRequest body) {
        UserAccount me = staff(u, role);
        workflow.settle(me, claimId, body);
        return query.staffDetail(me, claimId);
    }

    @PostMapping("/claims/{claimId}/reassign")
    public ClaimDetailView reassign(@RequestAttribute("username") String u, @RequestAttribute("role") Role role,
                                    @PathVariable String claimId, @Valid @RequestBody ReassignRequest body) {
        RoleGuard.require(role, Role.MANAGER);
        UserAccount me = current.of(u);
        workflow.reassign(me, claimId, body.officerId());
        return query.staffDetail(me, claimId);
    }
}
