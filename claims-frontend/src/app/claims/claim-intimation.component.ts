import { Component, ViewChild, inject } from '@angular/core';
import { CurrencyPipe, NgFor, NgIf, TitleCasePipe } from '@angular/common';
import { FormsModule, NgForm } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';
import { DataService } from '../services/data.service';
import { ClaimDetails, NATURES, NatureOfLoss } from '../models/models';

@Component({
  selector: 'app-claim-intimation',
  standalone: true,
  imports: [NgFor, NgIf, FormsModule, RouterLink, CurrencyPipe, TitleCasePipe],
  template: `
    <a class="back" routerLink="/claims">← Claim details</a>

    <div class="panel success" *ngIf="done as d">
      <h1>Claim registered</h1>
      <p>Your claim ID is <strong class="big">{{ d.claimId }}</strong></p>
      <p class="muted">Policy {{ d.policyNumber }} · {{ d.natureOfLoss | titlecase }} · {{ d.approxLossAmount | currency:'INR':'symbol':'1.0-0' }}</p>
      <div class="actions">
        <a class="btn" [routerLink]="['/claims', d.claimId]">Track this claim</a>
        <a class="btn ghost" routerLink="/claims">All claims</a>
        <button class="btn ghost" (click)="reset()">Register another</button>
      </div>
    </div>

    <ng-container *ngIf="!done">
      <h1>Claim intimation</h1>
      <p class="muted">Tell us what happened. Fields marked * are required.</p>
      <form class="panel form-grid" #f="ngForm" (ngSubmit)="submit()" novalidate>
        <div>
          <label for="policy">Policy number *</label>
          <select id="policy" name="policy" [(ngModel)]="policyNumber" required #pol="ngModel">
            <option value="" disabled>Select active policy</option>
            <option *ngFor="let p of activePolicies" [value]="p.policyNumber">{{ p.policyNumber }} · {{ p.productName }}</option>
          </select>
          <small class="error" *ngIf="pol.invalid && f.submitted">Select a policy.</small>
        </div>
        <div>
          <label for="nature">Nature of loss *</label>
          <select id="nature" name="nature" [(ngModel)]="natureOfLoss" required #nat="ngModel">
            <option value="" disabled>Select nature of loss</option>
            <option *ngFor="let n of natures" [value]="n">{{ n | titlecase }}</option>
          </select>
          <small class="error" *ngIf="nat.invalid && f.submitted">Select the nature of loss.</small>
        </div>
        <div>
          <label for="ld">Loss date *</label>
          <input id="ld" name="ld" type="date" [max]="today" [(ngModel)]="lossDate" required #ldate="ngModel">
          <small class="error" *ngIf="ldate.invalid && f.submitted">Enter the loss date.</small>
          <small class="error" *ngIf="dateError">{{ dateError }}</small>
        </div>
        <div>
          <label for="lt">Loss time *</label>
          <input id="lt" name="lt" type="time" [(ngModel)]="lossTime" required #ltime="ngModel">
          <small class="error" *ngIf="ltime.invalid && f.submitted">Enter the loss time.</small>
        </div>
        <div class="full">
          <label for="loc">Location of loss *</label>
          <input id="loc" name="loc" [(ngModel)]="lossLocation" required maxlength="200" #loc="ngModel" placeholder="Address, city">
          <small class="error" *ngIf="loc.invalid && f.submitted">Enter the location.</small>
        </div>
        <div>
          <label for="ph">Contact number *</label>
          <input id="ph" name="ph" [(ngModel)]="contactNumber" required pattern="[0-9]{10}" maxlength="10" #ph="ngModel" placeholder="10-digit mobile">
          <small class="error" *ngIf="ph.invalid && f.submitted">Enter a valid 10-digit number.</small>
        </div>
        <div>
          <label for="amt">Approximate loss amount (INR) *</label>
          <input id="amt" name="amt" type="number" min="1" [(ngModel)]="approxLossAmount" required #amt="ngModel">
          <small class="error" *ngIf="amt.invalid && f.submitted">Enter an amount greater than 0.</small>
        </div>
        <div class="full">
          <label for="rem">Remarks *</label>
          <textarea id="rem" name="rem" rows="3" maxlength="1000" [(ngModel)]="remarks" required #rem="ngModel"></textarea>
          <small class="error" *ngIf="rem.invalid && f.submitted">Enter remarks.</small>
        </div>
        <div class="full actions">
          <p class="error" *ngIf="error">{{ error }}</p>
          <button class="btn" type="submit" [disabled]="saving">{{ saving ? 'Submitting…' : 'Submit claim' }}</button>
          <a class="btn ghost" routerLink="/claims">Cancel</a>
        </div>
      </form>
    </ng-container>
  `
})
export class ClaimIntimationComponent {
  data = inject(DataService);
  natures = NATURES;
  today = new Date().toISOString().slice(0, 10);

  policyNumber = ''; natureOfLoss = ''; lossDate = ''; lossTime = '';
  lossLocation = ''; contactNumber = ''; approxLossAmount: number | null = null; remarks = '';
  done: ClaimDetails | null = null;
  saving = false;
  error = '';

  get activePolicies() { return this.data.policies().filter(p => p.policyStatus === 'ACTIVE'); }

  get dateError(): string {
    const p = this.data.policies().find(x => x.policyNumber === this.policyNumber);
    if (!p || !this.lossDate) { return ''; }
    return this.lossDate < p.issueDate || this.lossDate > p.expiryDate
      ? `Loss date must fall within the policy period (${p.issueDate} to ${p.expiryDate}).` : '';
  }

  submit(): void {
    const f = this.form;
    if (f && (f.invalid || this.dateError)) { return; }
    this.saving = true;
    this.error = '';
    this.data.addClaim({
      policyNumber: this.policyNumber, lossDate: this.lossDate, lossTime: this.lossTime,
      natureOfLoss: this.natureOfLoss as NatureOfLoss, lossLocation: this.lossLocation.trim(),
      remarks: this.remarks.trim(), contactNumber: this.contactNumber, approxLossAmount: this.approxLossAmount ?? 0
    }).subscribe({
      next: c => { this.saving = false; this.done = c; },
      error: (e: HttpErrorResponse) => {
        this.saving = false;
        this.error = e.error?.message ?? 'Could not register the claim. Please try again.';
      }
    });
  }

  reset(): void {
    // The form is re-created by *ngIf once `done` is cleared, so only the model needs resetting.
    this.done = null;
    this.policyNumber = this.natureOfLoss = this.lossDate = this.lossTime = this.lossLocation = this.contactNumber = this.remarks = '';
    this.approxLossAmount = null;
    this.error = '';
  }

  @ViewChild('f') form?: NgForm;
}
