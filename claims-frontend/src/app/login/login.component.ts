import { Component, inject } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { NgIf } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../core/auth.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [FormsModule, NgIf],
  template: `
    <div class="login-wrap">
      <form class="login-card" #f="ngForm" (ngSubmit)="submit()">
        <div class="brand-mark">C</div>
        <h1>Claims Portal</h1>
        <p class="muted">Sign in to manage your policies and claims</p>
        <label for="u">Username</label>
        <input id="u" name="u" [(ngModel)]="username" required autocomplete="username">
        <label for="p">Password</label>
        <input id="p" name="p" type="password" [(ngModel)]="password" required autocomplete="current-password">
        <p class="error" *ngIf="error">{{ error }}</p>
        <button class="btn block" type="submit" [disabled]="f.invalid || busy">{{ busy ? 'Signing in…' : 'Sign in' }}</button>
        <p class="hint">Customer: <b>aisha</b> / Pass&#64;123 &nbsp;·&nbsp; <b>ravi</b> / Ravi&#64;123<br>
          Claims staff: <b>officer1</b> / Officer&#64;123 &nbsp;·&nbsp; <b>manager1</b> / Manager&#64;123</p>
      </form>
    </div>
  `
})
export class LoginComponent {
  private auth = inject(AuthService);
  private router = inject(Router);
  username = '';
  password = '';
  error = '';
  busy = false;

  submit(): void {
    this.busy = true;
    this.error = '';
    this.auth.login(this.username, this.password).subscribe({
      next: s => this.router.navigate([s.role === 'CLAIMANT' ? '/policies' : '/staff/dashboard']),
      error: (e: HttpErrorResponse) => {
        this.busy = false;
        this.error = e.status === 0 ? 'Cannot reach the server. Is the backend running?'
          : e.status === 401 ? 'Invalid username or password.' : 'Sign-in failed. Please try again.';
      }
    });
  }
}
