import { Injectable, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, tap } from 'rxjs';
import { API_URL } from '../core/api.config';
import { ClaimDetails, NewClaim, PolicyDetails } from '../models/models';

/** Loads policies and claims of the logged-in user from the Spring Boot API. */
@Injectable({ providedIn: 'root' })
export class DataService {
  private http = inject(HttpClient);

  readonly policies = signal<PolicyDetails[]>([]);
  readonly claims = signal<ClaimDetails[]>([]);
  readonly loading = signal(false);
  readonly loadError = signal('');

  load(): void {
    this.loading.set(true);
    this.loadError.set('');
    this.http.get<PolicyDetails[]>(`${API_URL}/policies`).subscribe({
      next: p => this.policies.set(p),
      error: () => this.loadError.set('Could not load policies. Is the backend running?')
    });
    this.http.get<ClaimDetails[]>(`${API_URL}/claims`).subscribe({
      next: c => { this.claims.set(c); this.loading.set(false); },
      error: () => { this.loading.set(false); this.loadError.set('Could not load claims. Is the backend running?'); }
    });
  }

  addClaim(claim: NewClaim): Observable<ClaimDetails> {
    return this.http.post<ClaimDetails>(`${API_URL}/claims`, claim)
      .pipe(tap(c => this.claims.update(list => [c, ...list])));
  }

  clear(): void { this.policies.set([]); this.claims.set([]); this.loadError.set(''); }
}
