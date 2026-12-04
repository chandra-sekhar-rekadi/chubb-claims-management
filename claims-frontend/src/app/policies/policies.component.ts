import { Component, inject } from '@angular/core';
import { DatePipe, NgFor, NgIf, TitleCasePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { DataService } from '../services/data.service';

@Component({
  selector: 'app-policies',
  standalone: true,
  imports: [NgFor, NgIf, FormsModule, DatePipe, TitleCasePipe],
  template: `
    <div class="row">
      <div><h1>My policies</h1><p class="muted">{{ list.length }} of {{ data.policies().length }} policies</p></div>
      <div class="filters">
        <select [(ngModel)]="status" aria-label="Filter by status">
          <option value="">All statuses</option><option value="ACTIVE">Active</option><option value="EXPIRED">Expired</option>
        </select>
      </div>
    </div>
    <div class="panel table-wrap">
      <table>
        <thead><tr>
          <th>Policy number</th><th>Status</th><th>Issue date</th><th>Expiry date</th>
          <th>Policy holder</th><th>LOB</th><th>Product</th>
        </tr></thead>
        <tbody>
          <tr *ngFor="let p of list">
            <td><strong>{{ p.policyNumber }}</strong></td>
            <td><span class="badge" [attr.data-s]="p.policyStatus">{{ p.policyStatus | titlecase }}</span></td>
            <td>{{ p.issueDate | date:'dd MMM yyyy' }}</td>
            <td>{{ p.expiryDate | date:'dd MMM yyyy' }}</td>
            <td>{{ p.policyHolderName }}</td>
            <td>{{ p.lobName }}</td>
            <td>{{ p.productName }}</td>
          </tr>
          <tr *ngIf="list.length === 0"><td colspan="7" class="muted center">No policies found.</td></tr>
        </tbody>
      </table>
    </div>
  `
})
export class PoliciesComponent {
  data = inject(DataService);
  status = '';
  get list() { return this.data.policies().filter(p => !this.status || p.policyStatus === this.status); }
}
