import { Component, inject } from '@angular/core';
import { CurrencyPipe, DatePipe, NgFor, NgIf, TitleCasePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { DataService } from '../services/data.service';
import { NATURES, STATUSES, STATUS_LABEL } from '../models/models';

@Component({
  selector: 'app-claim-list',
  standalone: true,
  imports: [NgFor, NgIf, FormsModule, RouterLink, CurrencyPipe, DatePipe, TitleCasePipe],
  template: `
    <div class="row">
      <div><h1>Claim details</h1><p class="muted">{{ list.length }} of {{ data.claims().length }} claims</p></div>
      <a class="btn" routerLink="/claims/new">+ Register claim</a>
    </div>

    <div class="panel filter-bar">
      <div><label for="q">Search</label>
        <input id="q" [(ngModel)]="search" placeholder="Claim ID, location, remarks"></div>
      <div><label for="pol">Policy number</label>
        <select id="pol" [(ngModel)]="policy"><option value="">All</option>
          <option *ngFor="let p of data.policies()" [value]="p.policyNumber">{{ p.policyNumber }}</option></select></div>
      <div><label for="nat">Nature of loss</label>
        <select id="nat" [(ngModel)]="nature"><option value="">All</option>
          <option *ngFor="let n of natures" [value]="n">{{ n | titlecase }}</option></select></div>
      <div><label for="st">Status</label>
        <select id="st" [(ngModel)]="status"><option value="">All</option>
          <option *ngFor="let s of statuses" [value]="s">{{ label(s) }}</option></select></div>
      <div><label for="from">Loss date from</label><input id="from" type="date" [(ngModel)]="from"></div>
      <div><label for="to">Loss date to</label><input id="to" type="date" [(ngModel)]="to"></div>
      <div><label for="min">Min amount</label><input id="min" type="number" min="0" [(ngModel)]="minAmt"></div>
      <div class="end"><button class="btn ghost" (click)="clear()">Clear</button></div>
    </div>

    <div class="panel table-wrap">
      <table>
        <thead><tr>
          <th>Claim ID</th><th>Status</th><th>Policy number</th><th>Loss date</th><th>Loss time</th><th>Nature of loss</th>
          <th>Location</th><th>Contact</th><th class="num">Approx. amount</th><th>Remarks</th><th>Registered on</th><th></th>
        </tr></thead>
        <tbody>
          <tr *ngFor="let c of list">
            <td><a class="link" [routerLink]="['/claims', c.claimId]"><strong>{{ c.claimId }}</strong></a></td>
            <td><span class="badge" [attr.data-st]="c.status">{{ label(c.status) }}</span></td>
            <td>{{ c.policyNumber }}</td>
            <td>{{ c.lossDate | date:'dd MMM yyyy' }}</td>
            <td>{{ c.lossTime }}</td>
            <td><span class="badge" [attr.data-n]="c.natureOfLoss">{{ c.natureOfLoss | titlecase }}</span></td>
            <td>{{ c.lossLocation }}</td>
            <td>{{ c.contactNumber }}</td>
            <td class="num">{{ c.approxLossAmount | currency:'INR':'symbol':'1.0-0' }}</td>
            <td class="remarks">{{ c.remarks }}</td>
            <td>{{ c.createdOn | date:'dd MMM yyyy, HH:mm' }}</td>
            <td><a class="btn ghost sm" [routerLink]="['/claims', c.claimId]">Track</a></td>
          </tr>
          <tr *ngIf="list.length === 0"><td colspan="12" class="muted center">No claims match the filters.</td></tr>
        </tbody>
      </table>
    </div>
  `
})
export class ClaimListComponent {
  data = inject(DataService);
  natures = NATURES;
  statuses = STATUSES;
  label = (s: string) => STATUS_LABEL[s as keyof typeof STATUS_LABEL] ?? s;
  search = ''; policy = ''; nature = ''; status = ''; from = ''; to = ''; minAmt: number | null = null;

  get list() {
    const q = this.search.trim().toLowerCase();
    return this.data.claims().filter(c =>
      (!q || [c.claimId, c.lossLocation, c.remarks].some(v => v.toLowerCase().includes(q))) &&
      (!this.policy || c.policyNumber === this.policy) &&
      (!this.nature || c.natureOfLoss === this.nature) &&
      (!this.status || c.status === this.status) &&
      (!this.from || c.lossDate >= this.from) &&
      (!this.to || c.lossDate <= this.to) &&
      (this.minAmt === null || c.approxLossAmount >= this.minAmt));
  }

  clear(): void { this.search = this.policy = this.nature = this.status = this.from = this.to = ''; this.minAmt = null; }
}
