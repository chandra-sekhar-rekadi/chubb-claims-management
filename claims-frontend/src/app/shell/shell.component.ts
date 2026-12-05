import { Component, OnDestroy, OnInit, inject } from '@angular/core';
import { NgIf, TitleCasePipe } from '@angular/common';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { DataService } from '../services/data.service';
import { WorkflowService } from '../services/workflow.service';

@Component({
  selector: 'app-shell',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive, NgIf, TitleCasePipe],
  template: `
    <header class="top">
      <div class="brand"><span class="brand-mark sm">C</span> Claims Portal</div>
      <nav>
        <ng-container *ngIf="!auth.isStaff">
          <a routerLink="/policies" routerLinkActive="on">Policies</a>
          <a routerLink="/claims" routerLinkActive="on" [routerLinkActiveOptions]="{ exact: false }">Claims</a>
        </ng-container>
        <ng-container *ngIf="auth.isStaff">
          <a routerLink="/staff/dashboard" routerLinkActive="on">Dashboard</a>
          <a routerLink="/staff/claims" routerLinkActive="on">Claim queue</a>
        </ng-container>
        <a routerLink="/notifications" routerLinkActive="on">Notifications
          <span class="count" *ngIf="ws.unread() > 0">{{ ws.unread() }}</span></a>
      </nav>
      <div class="user">
        <span>{{ auth.user()?.fullName }}</span>
        <span class="role-chip" *ngIf="auth.isStaff">{{ auth.role | titlecase }}</span>
        <button class="btn light" (click)="logout()">Logout</button>
      </div>
    </header>
    <main>
      <p class="panel error" *ngIf="data.loadError()">{{ data.loadError() }}</p>
      <router-outlet />
    </main>
  `
})
export class ShellComponent implements OnInit, OnDestroy {
  auth = inject(AuthService);
  data = inject(DataService);
  ws = inject(WorkflowService);
  private router = inject(Router);
  private timer: ReturnType<typeof setInterval> | undefined;

  ngOnInit(): void {
    if (!this.auth.isStaff) { this.data.load(); }     // policies/claims grid is for customers; staff use /api/staff/*
    this.ws.refreshUnread();
    this.timer = setInterval(() => this.ws.refreshUnread(), 30000);   // simple polling for the bell badge
  }

  ngOnDestroy(): void { if (this.timer) { clearInterval(this.timer); } }

  logout(): void {
    this.auth.logout();
    this.data.clear();
    this.ws.unread.set(0);
    this.router.navigate(['/login']);
  }
}
