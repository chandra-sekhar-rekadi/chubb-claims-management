import { Component, Input, OnInit, inject, signal } from '@angular/core';
import { CurrencyPipe, DatePipe, NgFor, NgIf, TitleCasePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';
import { ClaimStatus, STATUS_LABEL } from '../models/models';
import { ClaimDetailView, InfoRequestView } from '../models/workflow.models';
import { WorkflowService } from '../services/workflow.service';
import { ClaimTimelineComponent, InfoRequestsComponent } from '../shared/claim-timeline.component';

/** Claimant: where is my claim, what does the officer need from me, what was decided. Route: /claims/:claimId */
@Component({
  selector: 'app-claim-track',
  standalone: true,
  imports: [NgIf, NgFor, FormsModule, RouterLink, CurrencyPipe, DatePipe, TitleCasePipe, ClaimTimelineComponent, InfoRequestsComponent],
  template: `
    <a class="back" routerLink="/claims">← My claims</a>
    <p class="panel error" *ngIf="error">{{ error }}</p>

    <ng-container *ngIf="view() as v">
      <div class="row">
        <div>
          <h1>Claim {{ v.claim.claimId }}</h1>
          <p class="muted">Policy {{ v.claim.policyNumber }} · {{ v.policy.productName }} ({{ v.policy.lobName }})</p>
        </div>
        <span class="badge lg" [attr.data-st]="v.claim.status">{{ label(v.claim.status) }}</span>
      </div>

      <ol class="stepper">
        <li *ngFor="let s of steps(v)" [attr.data-state]="s.state"><span class="bubble"></span>{{ s.label }}</li>
      </ol>

      <!-- officer needs something from the claimant -->
      <div class="panel callout" *ngIf="openRequest(v) as r">
        <h2>We need more information</h2>
        <p><strong>{{ r.requestedByName }}</strong> asked: {{ r.requestText }}</p>
        <label for="reply">Your reply *</label>
        <textarea id="reply" rows="3" maxlength="1000" [(ngModel)]="reply" placeholder="Type the details here"></textarea>
        <p class="error" *ngIf="actionError">{{ actionError }}</p>
        <div class="actions">
          <button class="btn" (click)="send(v, r)" [disabled]="busy || !reply.trim()">{{ busy ? 'Sending…' : 'Send reply' }}</button>
        </div>
      </div>

      <!-- decision -->
      <div class="panel decision" *ngIf="v.decision as d" [attr.data-d]="d.decision">
        <h2>{{ d.decision === 'APPROVED' ? 'Claim approved' : 'Claim rejected' }}</h2>
        <p *ngIf="d.decision === 'APPROVED'">Approved amount: <strong>{{ d.approvedAmount | currency:'INR':'symbol':'1.0-0' }}</strong></p>
        <p>{{ d.reason }}</p>
        <p class="muted small">Decided by {{ d.decidedByName }} on {{ d.decidedOn | date:'dd MMM yyyy, HH:mm' }}</p>
        <p *ngIf="v.settlement as s" class="paid">
          Paid <strong>{{ s.settledAmount | currency:'INR':'symbol':'1.0-0' }}</strong> on {{ s.settledOn | date:'dd MMM yyyy' }}
          · payment reference <strong>{{ s.paymentReference }}</strong>
        </p>
        <p *ngIf="!v.settlement && d.decision === 'APPROVED'" class="muted">Payment is being processed.</p>
      </div>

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
            <dt>Handled by</dt><dd>{{ v.assignedOfficerName || 'Waiting to be picked up' }}</dd>
          </dl>
        </section>
        <section class="panel">
          <h2>Progress</h2>
          <app-claim-timeline [entries]="v.timeline" />
        </section>
      </div>

      <section class="panel" *ngIf="v.infoRequests.length > 0">
        <h2>Information requested</h2>
        <app-info-requests [requests]="v.infoRequests" />
      </section>
    </ng-container>
  `
})
export class ClaimTrackComponent implements OnInit {
  @Input() claimId = '';          // bound from the route (withComponentInputBinding)
  private ws = inject(WorkflowService);
  view = signal<ClaimDetailView | null>(null);
  error = '';
  actionError = '';
  reply = '';
  busy = false;

  ngOnInit(): void {
    this.ws.track(this.claimId).subscribe({
      next: v => this.view.set(v),
      error: (e: HttpErrorResponse) => { this.error = e.error?.message ?? 'Could not load this claim.'; }
    });
  }

  label(s: string): string { return STATUS_LABEL[s as ClaimStatus] ?? s; }

  openRequest(v: ClaimDetailView): InfoRequestView | null {
    return v.allowedActions.includes('RESPOND_INFO') ? (v.infoRequests.find(r => !r.responseText) ?? null) : null;
  }

  steps(v: ClaimDetailView): { label: string; state: string }[] {
    const s = v.claim.status;
    const at: Record<ClaimStatus, number> = { SUBMITTED: 0, UNDER_REVIEW: 1, INFO_REQUESTED: 1, ASSESSED: 2, APPROVED: 3, REJECTED: 3, SETTLED: 4 };
    const labels = ['Submitted', 'Under review', 'Assessed', s === 'REJECTED' ? 'Rejected' : s === 'APPROVED' || s === 'SETTLED' ? 'Approved' : 'Decision', 'Settled'];
    const cur = at[s];
    const closed = s === 'SETTLED' || s === 'REJECTED';
    return labels.map((label, i) => ({ label, state: i < cur || (closed && i === cur) ? 'done' : i === cur ? 'current' : 'todo' }));
  }

  send(v: ClaimDetailView, r: InfoRequestView): void {
    this.busy = true;
    this.actionError = '';
    this.ws.respond(v.claim.claimId, r.requestId, this.reply.trim()).subscribe({
      next: nv => { this.busy = false; this.reply = ''; this.view.set(nv); this.ws.refreshUnread(); },
      error: (e: HttpErrorResponse) => { this.busy = false; this.actionError = e.error?.message ?? 'Could not send your reply.'; }
    });
  }
}
