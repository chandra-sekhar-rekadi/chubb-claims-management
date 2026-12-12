import { Injectable, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, tap } from 'rxjs';
import { Role, Session } from '../models/models';
import { API_URL } from './api.config';

const KEY = 'claims.session';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private http = inject(HttpClient);
  private readonly current = signal<Session | null>(this.restore());
  readonly user = this.current.asReadonly();

  get isLoggedIn(): boolean { return this.current() !== null; }
  get token(): string | null { return this.current()?.token ?? null; }
  /** Sessions saved before roles existed are treated as claimant sessions. */
  get role(): Role { return this.current()?.role ?? 'CLAIMANT'; }
  get isStaff(): boolean { return this.role !== 'CLAIMANT'; }
  get isManager(): boolean { return this.role === 'MANAGER'; }

  login(username: string, password: string): Observable<Session> {
    return this.http.post<Session>(`${API_URL}/auth/login`, { username, password }).pipe(
      tap(s => {
        this.current.set(s);
        try 
        { 
          sessionStorage.setItem(KEY, JSON.stringify(s)); 
        } 
        catch 
        {

        }
      }));
  }

  logout(): void {
    this.current.set(null);
    try 
    { 
      sessionStorage.removeItem(KEY); 
    } 
    catch 
    { 
      /* storage unavailable */
    }
  }

  private restore(): Session | null {
    try {
      const raw = sessionStorage.getItem(KEY);
      return raw ? (JSON.parse(raw) as Session) : null;
    } catch { return null; }
  }
}
