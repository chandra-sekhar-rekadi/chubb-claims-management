import { Component, OnInit, inject, signal } from '@angular/core';
import { CurrencyPipe, DecimalPipe, NgFor, NgIf } from '@angular/common';
import { RouterLink } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';
import { ClaimStatus, STATUS_LABEL } from '../models/models';
import { DashboardView, Slice } from '../models/workflow.models';
import { WorkflowService } from '../services/workflow.service';

/** Team workload, performance and outstanding liability exposure. Route: /staff/dashboard */
@Component({
  selector: 'app-staff-dashboard',
  standalone: true,
  imports: [NgIf, NgFor, RouterLink, CurrencyPipe, DecimalPipe],
  template: `
    <div class="row">
      <div><h1>Claims dashboard</h1><p class="muted">Workload, team performance and outstanding liability</p></div>
      <a class="btn" routerLink="/staff/claims">Go to claim queue</a>
    </div>
    <p class="panel error" *ngIf="error">{{ error }}</p>

    <ng-container *ngIf="data() as d">
      <div class="kpis">
        <div class="kpi"><span>Open claims</span><strong>{{ d.totals.open }}</strong><small>{{ d.totals.closed }} closed</small></div>
        <div class="kpi" [class.warn]="d.totals.unassigned > 0"><span>Unassigned</span><strong>{{ d.totals.unassigned }}</strong>
          <small><a class="link" routerLink="/staff/claims">waiting to be picked up</a></small></div>
        <div class="kpi accent"><span>Outstanding liability</span><strong>{{ d.exposure.openExposure | currency:'INR':'symbol':'1.0-0' }}</strong><small>on {{ d.totals.open }} open claims</small></div>
        <div class="kpi"><span>Approved, awaiting payment</span><strong>{{ d.exposure.approvedAwaitingSettlement | currency:'INR':'symbol':'1.0-0' }}</strong><small>part of the liability</small></div>
        <div class="kpi"><span>Settled to date</span><strong>{{ d.exposure.settledToDate | currency:'INR':'symbol':'1.0-0' }}</strong><small>paid out</small></div>
      </div>

      <div class="grid2">
        <section class="panel">
          <h2>Claims by status</h2>
          <div class="bar-row" *ngFor="let s of d.byStatus">
            <span class="bar-label"><span class="badge" [attr.data-st]="s.status">{{ label(s.status) }}</span></span>
            <span class="bar"><i [style.width.%]="pct(s.count, maxCount(d))" [attr.data-st]="s.status"></i></span>
            <span class="bar-val">{{ s.count }}<small *ngIf="s.exposure > 0"> · {{ s.exposure | currency:'INR':'symbol':'1.0-0' }}</small></span>
          </div>
        </section>
        <section class="panel">
          <h2>Ageing of open claims</h2>
          <div class="chips">
            <div class="chip"><strong>{{ d.aging.upTo2Days }}</strong><span>0–2 days</span></div>
            <div class="chip"><strong>{{ d.aging.from3To7Days }}</strong><span>3–7 days</span></div>
            <div class="chip" [class.bad]="d.aging.over7Days > 0"><strong>{{ d.aging.over7Days }}</strong><span>over 7 days</span></div>
          </div>
          <h2 class="mt">My workload</h2>
          <ng-container *ngIf="d.mine as m; else none">
            <div class="chips">
              <div class="chip"><strong>{{ m.inProgress }}</strong><span>in progress</span></div>
              <div class="chip"><strong>{{ m.awaitingInfo }}</strong><span>awaiting claimant</span></div>
              <div class="chip"><strong>{{ m.closed }}</strong><span>closed</span></div>
            </div>
            <p class="muted small">Open liability on my claims: {{ m.openExposure | currency:'INR':'symbol':'1.0-0' }}</p>
          </ng-container>
          <ng-template #none><p class="muted">No claims assigned to you yet.</p></ng-template>
        </section>
      </div>

      <div class="grid2">
        <section class="panel">
          <h2>Liability by line of business</h2>
          <p class="muted" *ngIf="d.exposureByLob.length === 0">No open claims.</p>
          <div class="bar-row" *ngFor="let s of d.exposureByLob">
            <span class="bar-label">{{ s.label }}</span>
            <span class="bar"><i [style.width.%]="pct(s.exposure, maxExposure(d.exposureByLob))"></i></span>
            <span class="bar-val">{{ s.exposure | currency:'INR':'symbol':'1.0-0' }}<small> · {{ s.count }}</small></span>
          </div>
        </section>
        <section class="panel">
          <h2>Liability by nature of loss</h2>
          <p class="muted" *ngIf="d.exposureByNature.length === 0">No open claims.</p>
          <div class="bar-row" *ngFor="let s of d.exposureByNature">
            <span class="bar-label">{{ s.label }}</span>
            <span class="bar"><i [style.width.%]="pct(s.exposure, maxExposure(d.exposureByNature))"></i></span>
            <span class="bar-val">{{ s.exposure | currency:'INR':'symbol':'1.0-0' }}<small> · {{ s.count }}</small></span>
          </div>
        </section>
      </div>

      <section class="panel table-wrap">
        <h2 class="pad">Team workload &amp; performance</h2>
        <table>
          <thead><tr>
            <th>Officer</th><th class="num">Assigned</th><th class="num">In progress</th><th class="num">Awaiting claimant</th>
            <th class="num">Closed</th><th class="num">Settled</th><th class="num">Rejected</th>
            <th class="num">Open liability</th><th class="num">Avg. days to decision</th>
          </tr></thead>
          <tbody>
            <tr *ngFor="let o of d.team" [class.me]="o.userId === d.mine?.userId">
              <td><strong>{{ o.fullName }}</strong></td>
              <td class="num">{{ o.assigned }}</td><td class="num">{{ o.inProgress }}</td><td class="num">{{ o.awaitingInfo }}</td>
              <td class="num">{{ o.closed }}</td><td class="num">{{ o.settled }}</td><td class="num">{{ o.rejected }}</td>
              <td class="num">{{ o.openExposure | currency:'INR':'symbol':'1.0-0' }}</td>
              <td class="num">{{ o.avgDaysToDecision === null ? '—' : (o.avgDaysToDecision | number:'1.0-1') }}</td>
            </tr>
            <tr *ngIf="d.team.length === 0"><td colspan="9" class="muted center">No officers yet.</td></tr>
          </tbody>
        </table>
      </section>
    </ng-container>
  `
})
export class StaffDashboardComponent implements OnInit {
  private ws = inject(WorkflowService);
  data = signal<DashboardView | null>(null);
  error = '';

  ngOnInit(): void {
    this.ws.dashboard().subscribe({
      next: v => this.data.set(v),
      error: (e: HttpErrorResponse) => { this.error = e.error?.message ?? 'Could not load the dashboard.'; }
    });
  }

  label(s: string): string { return STATUS_LABEL[s as ClaimStatus] ?? s; }
  pct(v: number, max: number): number { return max > 0 ? Math.max(2, Math.round((v / max) * 100)) : 0; }
  maxCount(d: DashboardView): number { return Math.max(0, ...d.byStatus.map(s => s.count)); }
  maxExposure(slices: Slice[]): number { return Math.max(0, ...slices.map(s => s.exposure)); }
}
