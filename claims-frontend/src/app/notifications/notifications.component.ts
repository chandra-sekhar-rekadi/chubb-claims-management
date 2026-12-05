import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe, NgFor, NgIf } from '@angular/common';
import { RouterLink } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { NotificationItem } from '../models/workflow.models';
import { WorkflowService } from '../services/workflow.service';

@Component({
  selector: 'app-notifications',
  standalone: true,
  imports: [NgFor, NgIf, RouterLink, DatePipe],
  template: `
    <div class="row">
      <div><h1>Notifications</h1><p class="muted">{{ ws.unread() }} unread</p></div>
      <button class="btn ghost" (click)="readAll()" [disabled]="ws.unread() === 0">Mark all as read</button>
    </div>
    <p class="panel error" *ngIf="error">{{ error }}</p>
    <div class="panel" *ngIf="!error && loaded() && items().length === 0"><p class="muted center">Nothing yet. Updates on your claims will show up here.</p></div>
    <ul class="notif-list">
      <li *ngFor="let n of items()" [class.unread]="!n.read">
        <div>
          <p>{{ n.message }}</p>
          <p class="muted small">{{ n.createdOn | date:'dd MMM yyyy, HH:mm' }} · claim {{ n.claimId }}</p>
        </div>
        <a class="btn ghost sm" [routerLink]="auth.isStaff ? ['/staff/claims', n.claimId] : ['/claims', n.claimId]" (click)="open(n)">Open</a>
      </li>
    </ul>
  `
})
export class NotificationsComponent implements OnInit {
  ws = inject(WorkflowService);
  auth = inject(AuthService);
  items = signal<NotificationItem[]>([]);
  loaded = signal(false);
  error = '';

  ngOnInit(): void {
    this.ws.notifications().subscribe({
      next: n => { this.items.set(n.items); this.ws.unread.set(n.unread); this.loaded.set(true); },
      error: () => { this.error = 'Could not load notifications.'; }
    });
  }

  open(n: NotificationItem): void {
    if (n.read) { return; }
    this.ws.markRead(n.id).subscribe(() => this.ws.refreshUnread());
  }

  readAll(): void {
    this.ws.markAllRead().subscribe(() => {
      this.items.update(list => list.map(n => ({ ...n, read: true })));
      this.ws.unread.set(0);
    });
  }
}
