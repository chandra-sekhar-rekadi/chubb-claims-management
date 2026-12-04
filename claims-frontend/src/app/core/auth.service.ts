import { Injectable, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, tap } from 'rxjs';
import { Session } from '../models/models';
import { API_URL } from './api.config';

const KEY = 'claims.session';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private http = inject(HttpClient);
  private readonly current = signal<Session | null>(this.restore());
  readonly user = this.current.asReadonly();

  get isLoggedIn(): boolean { return this.current() !== null; }
  get token(): string | null { return this.current()?.token ?? null; }

  login(username: string, password: string): Observable<Session> {
    return this.http.post<Session>(`${API_URL}/auth/login`, { username, password }).pipe(
      tap(s => {
        this.current.set(s);
        try { sessionStorage.setItem(KEY, JSON.stringify(s)); } catch { /* storage unavailable */ }
      }));
  }

  logout(): void {
    this.current.set(null);
    try { sessionStorage.removeItem(KEY); } catch { /* storage unavailable */ }
  }

  private restore(): Session | null {
    try {
      const raw = sessionStorage.getItem(KEY);
      return raw ? (JSON.parse(raw) as Session) : null;
    } catch { return null; }
  }
}
