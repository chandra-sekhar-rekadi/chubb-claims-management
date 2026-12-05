import { Component, Input } from '@angular/core';
import { DatePipe, NgFor, NgIf } from '@angular/common';
import { STATUS_LABEL, ClaimStatus } from '../models/models';
import { InfoRequestView, TimelineEntry } from '../models/workflow.models';

/** Vertical status timeline (claim history), shared by the claimant and staff screens. */
@Component({
  selector: 'app-claim-timeline',
  standalone: true,
  imports: [NgFor, NgIf, DatePipe],
  template: `
    <ol class="timeline">
      <li *ngFor="let t of entries">
        <span class="dot" [attr.data-st]="t.toStatus"></span>
        <div>
          <strong>{{ label(t.toStatus) }}</strong>
          <span class="muted small"> · {{ t.changedOn | date:'dd MMM yyyy, HH:mm' }}</span>
          <p>{{ t.note }}</p>
          <p class="muted small">by {{ t.changedByName }}</p>
        </div>
      </li>
      <li *ngIf="entries.length === 0" class="muted">No activity yet.</li>
    </ol>
  `
})
export class ClaimTimelineComponent {
  @Input() entries: TimelineEntry[] = [];
  label(s: string): string { return STATUS_LABEL[s as ClaimStatus] ?? s; }
}

/** Questions asked by the claims officer and the claimant's answers. */
@Component({
  selector: 'app-info-requests',
  standalone: true,
  imports: [NgFor, NgIf, DatePipe],
  template: `
    <div class="qa" *ngFor="let r of requests">
      <p class="q"><strong>{{ r.requestedByName }} asked</strong> <span class="muted small">· {{ r.requestedOn | date:'dd MMM yyyy, HH:mm' }}</span><br>{{ r.requestText }}</p>
      <p class="a" *ngIf="r.responseText">
        <strong>Reply</strong> <span class="muted small">· {{ r.respondedOn | date:'dd MMM yyyy, HH:mm' }}</span><br>{{ r.responseText }}</p>
      <p class="a waiting" *ngIf="!r.responseText">Waiting for the claimant's reply.</p>
    </div>
    <p class="muted" *ngIf="requests.length === 0">No information has been requested.</p>
  `
})
export class InfoRequestsComponent {
  @Input() requests: InfoRequestView[] = [];
}
