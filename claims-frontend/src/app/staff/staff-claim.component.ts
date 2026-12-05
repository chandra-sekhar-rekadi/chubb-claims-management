import { Component, Input, OnInit, inject, signal } from '@angular/core';
import { CurrencyPipe, DatePipe, NgFor, NgIf, TitleCasePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';
import { Observable } from 'rxjs';
import { AuthService } from '../core/auth.service';
import { ClaimStatus, STATUS_LABEL } from '../models/models';
import { ClaimAction, ClaimDetailView, OfficerView } from '../models/workflow.models';
import { WorkflowService } from '../services/workflow.service';
import { ClaimTimelineComponent, InfoRequestsComponent } from '../shared/claim-timeline.component';

/**
 * Claims staff: review one claim and move it forward. The backend decides which actions are allowed
 * (view.allowedActions); this screen only shows the matching panels. Route: /staff/claims/:claimId
 */
@Component({
  selector: 'app-staff-claim',
  standalone: true,
  imports: [NgIf, NgFor, FormsModule, RouterLink, CurrencyPipe, DatePipe, TitleCasePipe, ClaimTimelineComponent, InfoRequestsComponent],
  template: `
    <a class="back" routerLink="/staff/claims">← Claim queue</a>
    <p class="panel error" *ngIf="loadError">{{ loadError }}</p>

    <ng-container *ngIf="view() as v">
      <div class="row">
        <div>
          <h1>Claim {{ v.claim.claimId }}</h1>
          <p class="muted">{{ v.claimantName }} · Policy {{ v.claim.policyNumber }} · {{ v.policy.productName }} ({{ v.policy.lobName }})</p>
        </div>
        <span class="badge lg" [attr.data-st]="v.claim.status">{{ label(v.claim.status) }}</span>
      </div>

      <p class="panel error" *ngIf="error">{{ error }}</p>

      <!-- ACTIONS -->
      <section class="panel actions-panel" *ngIf="v.allowedActions.length > 0">
        <h2>Next step</h2>

        <div *ngIf="can(v, 'PICK_UP')" class="action">
          <p>This claim is waiting in the queue. Take it to start the review.</p>
          <button class="btn" (click)="run(ws.pickUp(v.claim.claimId))" [disabled]="busy">Pick up this claim</button>
        </div>

        <div *ngIf="can(v, 'ASSESS')" class="action">
          <h3>Assess the loss</h3>
          <div class="form-grid">
            <div><label for="aa">Assessed amount (INR) *</label>
              <input id="aa" type="number" min="0" [(ngModel)]="assessAmount"></div>
            <div class="full"><label for="an">Assessment notes *</label>
              <textarea id="an" rows="3" maxlength="1000" [(ngModel)]="assessNotes" placeholder="Survey findings, documents checked…"></textarea></div>
          </div>
          <button class="btn" (click)="run(ws.assess(v.claim.claimId, assessAmount ?? 0, assessNotes.trim()))"
                  [disabled]="busy || assessAmount === null || assessAmount < 0 || !assessNotes.trim()">Save assessment</button>
        </div>

        <div *ngIf="can(v, 'REQUEST_INFO')" class="action">
          <h3>Ask the claimant for more information</h3>
          <label for="ri">Your question *</label>
          <textarea id="ri" rows="2" maxlength="1000" [(ngModel)]="infoText" placeholder="e.g. Please share the FIR number"></textarea>
          <button class="btn ghost" (click)="run(ws.requestInfo(v.claim.claimId, infoText.trim()))" [disabled]="busy || !infoText.trim()">Send request</button>
          <p class="muted small">The claim moves to “Info requested” until the claimant replies.</p>
        </div>

        <div *ngIf="can(v, 'DECIDE')" class="action">
          <h3>Decision</h3>
          <p class="muted">Assessed amount: <strong>{{ v.assessment?.assessedAmount | currency:'INR':'symbol':'1.0-0' }}</strong></p>
          <div class="form-grid">
            <div><label for="dt">Decision *</label>
              <select id="dt" [(ngModel)]="decisionType">
                <option value="APPROVED">Approve</option><option value="REJECTED">Reject</option></select></div>
            <div *ngIf="decisionType === 'APPROVED'"><label for="da">Approved amount (INR) *</label>
              <input id="da" type="number" min="1" [max]="v.assessment?.assessedAmount ?? 0" [(ngModel)]="approvedAmount">
              <small class="error" *ngIf="approvedTooHigh(v)">Cannot exceed the assessed amount.</small></div>
            <div class="full"><label for="dr">Reason *</label>
              <textarea id="dr" rows="2" maxlength="1000" [(ngModel)]="decisionReason" placeholder="Shown to the claimant"></textarea></div>
          </div>
          <button class="btn" (click)="run(ws.decide(v.claim.claimId, decisionType, decisionType === 'APPROVED' ? (approvedAmount ?? 0) : 0, decisionReason.trim()))"
                  [disabled]="busy || !decisionReason.trim() || (decisionType === 'APPROVED' && (!approvedAmount || approvedAmount <= 0 || approvedTooHigh(v)))">
            {{ decisionType === 'APPROVED' ? 'Approve claim' : 'Reject claim' }}</button>
        </div>

        <div *ngIf="can(v, 'SETTLE')" class="action">
          <h3>Settle the claim</h3>
          <p class="muted">Approved amount to pay: <strong>{{ v.decision?.approvedAmount | currency:'INR':'symbol':'1.0-0' }}</strong></p>
          <label for="pr">Payment reference *</label>
          <input id="pr" maxlength="50" [(ngModel)]="payRef" placeholder="e.g. NEFT-20261205-0001">
          <button class="btn" (click)="run(ws.settle(v.claim.claimId, payRef.trim()))" [disabled]="busy || !payRef.trim()">Record payment &amp; settle</button>
        </div>

        <div *ngIf="can(v, 'REASSIGN')" class="action">
          <h3>{{ v.assignedOfficerId ? 'Reassign' : 'Assign' }} (manager)</h3>
          <div class="inline">
            <select [(ngModel)]="officerId" aria-label="Officer">
              <option [ngValue]="null" disabled>Select officer</option>
              <option *ngFor="let o of officers()" [ngValue]="o.userId">{{ o.fullName }} ({{ o.role | titlecase }})</option>
            </select>
            <button class="btn ghost" (click)="run(ws.reassign(v.claim.claimId, officerId ?? 0))" [disabled]="busy || officerId === null">
              {{ v.assignedOfficerId ? 'Reassign' : 'Assign' }}</button>
          </div>
        </div>
      </section>

      <section class="panel" *ngIf="v.allowedActions.length === 0 && v.claim.status === 'INFO_REQUESTED'">
        <p class="muted">Waiting for the claimant to reply. You will be notified when they do.</p>
      </section>

      <div class="grid2">
        <section class="panel">
          <h2>Claim details</h2>
          <dl class="kv">
            <dt>Nature of loss</dt><dd>{{ v.claim.natureOfLoss | titlecase }}</dd>
            <dt>Loss date &amp; time</dt><dd>{{ v.claim.lossDate | date:'dd MMM yyyy' }} · {{ v.claim.lossTime }}</dd>
            <dt>Location</dt><dd>{{ v.claim.lossLocation }}</dd>
            <dt>Amount claimed</dt><dd>{{ v.claim.approxLossAmount | currency:'INR':'symbol':'1.0-0' }}</dd>
            <dt>Contact</dt><dd>{{ v.claim.contactNumber }}</dd>
            <dt>Remarks</dt><dd>{{ v.claim.remarks }}</dd>
            <dt>Registered</dt><dd>{{ v.claim.createdOn | date:'dd MMM yyyy, HH:mm' }}</dd>
            <dt>Handled by</dt><dd>{{ v.assignedOfficerName || 'Unassigned' }}</dd>
            <dt>Policy period</dt><dd>{{ v.policy.issueDate | date:'dd MMM yyyy' }} – {{ v.policy.expiryDate | date:'dd MMM yyyy' }} ({{ v.policy.policyStatus | titlecase }})</dd>
          </dl>
        </section>

        <section class="panel">
          <h2>Assessment &amp; outcome</h2>
          <p class="muted" *ngIf="!v.assessment && !v.decision">Not assessed yet.</p>
          <dl class="kv" *ngIf="v.assessment as a">
            <dt>Assessed amount</dt><dd><strong>{{ a.assessedAmount | currency:'INR':'symbol':'1.0-0' }}</strong></dd>
            <dt>Notes</dt><dd>{{ a.notes }}</dd>
            <dt>Assessed by</dt><dd>{{ a.assessedByName }} · {{ a.assessedOn | date:'dd MMM yyyy' }}</dd>
          </dl>
          <dl class="kv" *ngIf="v.decision as d">
            <dt>Decision</dt><dd><span class="badge" [attr.data-st]="d.decision">{{ d.decision | titlecase }}</span></dd>
            <dt>Approved amount</dt><dd>{{ d.approvedAmount | currency:'INR':'symbol':'1.0-0' }}</dd>
            <dt>Reason</dt><dd>{{ d.reason }}</dd>
            <dt>Decided by</dt><dd>{{ d.decidedByName }} · {{ d.decidedOn | date:'dd MMM yyyy' }}</dd>
          </dl>
          <dl class="kv" *ngIf="v.settlement as s">
            <dt>Paid</dt><dd><strong>{{ s.settledAmount | currency:'INR':'symbol':'1.0-0' }}</strong> on {{ s.settledOn | date:'dd MMM yyyy' }}</dd>
            <dt>Payment ref</dt><dd>{{ s.paymentReference }}</dd>
          </dl>
        </section>
      </div>

      <div class="grid2">
        <section class="panel"><h2>Timeline</h2><app-claim-timeline [entries]="v.timeline" /></section>
        <section class="panel"><h2>Information requests</h2><app-info-requests [requests]="v.infoRequests" /></section>
      </div>
    </ng-container>
  `
})
export class StaffClaimComponent implements OnInit {
  @Input() claimId = '';          // bound from the route (withComponentInputBinding)
  ws = inject(WorkflowService);
  private auth = inject(AuthService);

  view = signal<ClaimDetailView | null>(null);
  officers = signal<OfficerView[]>([]);
  loadError = '';
  error = '';
  busy = false;

  assessAmount: number | null = null; assessNotes = '';
  infoText = '';
  decisionType: 'APPROVED' | 'REJECTED' = 'APPROVED'; approvedAmount: number | null = null; decisionReason = '';
  payRef = '';
  officerId: number | null = null;

  ngOnInit(): void {
    this.ws.staffClaim(this.claimId).subscribe({
      next: v => this.show(v),
      error: (e: HttpErrorResponse) => { this.loadError = e.error?.message ?? 'Could not load this claim.'; }
    });
    if (this.auth.isManager) { this.ws.officers().subscribe(o => this.officers.set(o)); }
  }

  label(s: string): string { return STATUS_LABEL[s as ClaimStatus] ?? s; }
  can(v: ClaimDetailView, a: ClaimAction): boolean { return v.allowedActions.includes(a); }
  approvedTooHigh(v: ClaimDetailView): boolean {
    return this.approvedAmount !== null && v.assessment !== null && this.approvedAmount > v.assessment.assessedAmount;
  }

  /** Run one workflow call, then show the refreshed claim (or the server's reason for refusing). */
  run(call: Observable<ClaimDetailView>): void {
    this.busy = true;
    this.error = '';
    call.subscribe({
      next: v => { this.busy = false; this.show(v); },
      error: (e: HttpErrorResponse) => { this.busy = false; this.error = e.error?.message ?? 'That did not work. Please try again.'; }
    });
  }

  private show(v: ClaimDetailView): void {
    this.view.set(v);
    // sensible starting values for the next form
    this.assessAmount = this.assessAmount ?? v.claim.approxLossAmount;
    this.approvedAmount = v.assessment ? v.assessment.assessedAmount : this.approvedAmount;
    this.infoText = ''; this.payRef = ''; this.officerId = null;
    this.ws.refreshUnread();
  }
}
