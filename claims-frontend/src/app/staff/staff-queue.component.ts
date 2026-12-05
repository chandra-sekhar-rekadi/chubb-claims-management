import { Component, OnInit, inject, signal } from '@angular/core';
import { CurrencyPipe, DatePipe, NgFor, NgIf, TitleCasePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';
import { ClaimStatus, STATUSES, STATUS_LABEL } from '../models/models';
import { Scope, StaffClaimRow } from '../models/workflow.models';
import { WorkflowService } from '../services/workflow.service';

/** Claims staff: unassigned queue to pick from, my claims, all claims. Route: /staff/claims */
@Component({
  selector: 'app-staff-queue',
  standalone: true,
  imports: [NgFor, NgIf, FormsModule, RouterLink, CurrencyPipe, DatePipe, TitleCasePipe],
  template: `
    <div class="row">
      <div><h1>Claim queue</h1><p class="muted">{{ list.length }} of {{ rows().length }} claims</p></div>
    </div>

    <div class="tabs">
      <button *ngFor="let t of tabs" class="tab" [class.on]="scope === t.scope" (click)="setScope(t.scope)">{{ t.label }}</button>
    </div>

    <div class="panel filter-bar">
      <div><label for="q">Search</label><input id="q" [(ngModel)]="search" placeholder="Claim ID, policy, policy holder"></div>
      <div *ngIf="scope !== 'UNASSIGNED'"><label for="st">Status</label>
        <select id="st" [(ngModel)]="status" (ngModelChange)="load()"><option value="">All</option>
          <option *ngFor="let s of statuses" [value]="s">{{ label(s) }}</option></select></div>
      <div class="end"><button class="btn ghost" (click)="search = ''; status = ''; load()">Clear</button></div>
    </div>

    <p class="panel error" *ngIf="error">{{ error }}</p>

    <div class="panel table-wrap">
      <table>
        <thead><tr>
          <th>Claim ID</th><th>Status</th><th>Policy holder</th><th>LOB</th><th>Nature</th><th>Loss date</th>
          <th class="num">Claimed</th><th class="num">Exposure</th><th>Handler</th><th class="num">Age (days)</th><th></th>
        </tr></thead>
        <tbody>
          <tr *ngFor="let c of list">
            <td><a class="link" [routerLink]="['/staff/claims', c.claimId]"><strong>{{ c.claimId }}</strong></a><br><span class="muted small">{{ c.policyNumber }}</span></td>
            <td><span class="badge" [attr.data-st]="c.status">{{ label(c.status) }}</span></td>
            <td>{{ c.policyHolderName }}</td>
            <td>{{ c.lobName }}</td>
            <td><span class="badge" [attr.data-n]="c.natureOfLoss">{{ c.natureOfLoss | titlecase }}</span></td>
            <td>{{ c.lossDate | date:'dd MMM yyyy' }}</td>
            <td class="num">{{ c.approxLossAmount | currency:'INR':'symbol':'1.0-0' }}</td>
            <td class="num">{{ c.exposure | currency:'INR':'symbol':'1.0-0' }}</td>
            <td>{{ c.assignedOfficerName || '—' }}</td>
            <td class="num" [class.late]="c.ageDays > 7 && c.status !== 'SETTLED' && c.status !== 'REJECTED'">{{ c.ageDays }}</td>
            <td class="nowrap">
              <button class="btn sm" *ngIf="c.status === 'SUBMITTED' && !c.assignedOfficerId" (click)="pickUp(c)" [disabled]="busyId === c.claimId">
                {{ busyId === c.claimId ? 'Picking…' : 'Pick up' }}</button>
              <a class="btn ghost sm" [routerLink]="['/staff/claims', c.claimId]">Open</a>
            </td>
          </tr>
          <tr *ngIf="list.length === 0"><td colspan="11" class="muted center">{{ scope === 'UNASSIGNED' ? 'Nothing waiting to be picked up.' : 'No claims found.' }}</td></tr>
        </tbody>
      </table>
    </div>
  `
})
export class StaffQueueComponent implements OnInit {
  private ws = inject(WorkflowService);
  private router = inject(Router);

  tabs: { scope: Scope; label: string }[] = [
    { scope: 'UNASSIGNED', label: 'Unassigned queue' }, { scope: 'MINE', label: 'My claims' }, { scope: 'ALL', label: 'All claims' }
  ];
  statuses = STATUSES;
  scope: Scope = 'UNASSIGNED';
  status: ClaimStatus | '' = '';
  search = '';
  rows = signal<StaffClaimRow[]>([]);
  error = '';
  busyId = '';

  ngOnInit(): void { this.load(); }

  label(s: string): string { return STATUS_LABEL[s as ClaimStatus] ?? s; }

  setScope(s: Scope): void { this.scope = s; this.status = ''; this.load(); }

  load(): void {
    this.error = '';
    this.ws.staffClaims(this.scope, this.scope === 'UNASSIGNED' ? '' : this.status).subscribe({
      next: r => this.rows.set(r),
      error: (e: HttpErrorResponse) => { this.error = e.error?.message ?? 'Could not load claims.'; }
    });
  }

  get list(): StaffClaimRow[] {
    const q = this.search.trim().toLowerCase();
    return this.rows().filter(c => !q || [c.claimId, c.policyNumber, c.policyHolderName].some(v => v.toLowerCase().includes(q)));
  }

  pickUp(c: StaffClaimRow): void {
    this.busyId = c.claimId;
    this.ws.pickUp(c.claimId).subscribe({
      next: () => { this.busyId = ''; this.router.navigate(['/staff/claims', c.claimId]); },
      error: (e: HttpErrorResponse) => { this.busyId = ''; this.error = e.error?.message ?? 'Could not pick up the claim.'; this.load(); }
    });
  }
}
