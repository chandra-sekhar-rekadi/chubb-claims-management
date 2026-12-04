import { Component, OnInit, inject } from '@angular/core';
import { NgIf } from '@angular/common';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { DataService } from '../services/data.service';

@Component({
  selector: 'app-shell',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive, NgIf],
  template: `
    <header class="top">
      <div class="brand"><span class="brand-mark sm">C</span> Claims Portal</div>
      <nav>
        <a routerLink="/policies" routerLinkActive="on">Policies</a>
        <a routerLink="/claims" routerLinkActive="on">Claims</a>
      </nav>
      <div class="user">
        <span>{{ auth.user()?.fullName }}</span>
        <button class="btn light" (click)="logout()">Logout</button>
      </div>
    </header>
    <main>
      <p class="panel error" *ngIf="data.loadError()">{{ data.loadError() }}</p>
      <router-outlet />
    </main>
  `
})
export class ShellComponent implements OnInit {
  auth = inject(AuthService);
  data = inject(DataService);
  private router = inject(Router);

  ngOnInit(): void { this.data.load(); }

  logout(): void {
    this.auth.logout();
    this.data.clear();
    this.router.navigate(['/login']);
  }
}
