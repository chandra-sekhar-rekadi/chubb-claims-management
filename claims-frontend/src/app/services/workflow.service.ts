import { Injectable, inject, signal } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_URL } from '../core/api.config';
import { ClaimStatus } from '../models/models';
import {
  ClaimDetailView, DashboardView, NotificationsView, OfficerView, Scope, StaffClaimRow
} from '../models/workflow.models';

/** All V2 calls: claim tracking (claimant), staff queue/review/dashboard, notifications. */
@Injectable({ providedIn: 'root' })
export class WorkflowService {
  private http = inject(HttpClient);

  /** Number shown on the bell in the header. */
  readonly unread = signal(0);

  // ---- claimant ----
  track(claimId: string): Observable<ClaimDetailView> {
    return this.http.get<ClaimDetailView>(`${API_URL}/claims/${claimId}`);
  }
  respond(claimId: string, requestId: number, responseText: string): Observable<ClaimDetailView> {
    return this.http.post<ClaimDetailView>(`${API_URL}/claims/${claimId}/info-requests/${requestId}/response`, { responseText });
  }

  // ---- notifications ----
  notifications(): Observable<NotificationsView> {
    return this.http.get<NotificationsView>(`${API_URL}/notifications`);
  }
  refreshUnread(): void {
    this.notifications().subscribe({ next: n => this.unread.set(n.unread), error: () => { /* header badge is best-effort */ } });
  }
  markRead(id: number): Observable<void> { return this.http.post<void>(`${API_URL}/notifications/${id}/read`, {}); }
  markAllRead(): Observable<void> { return this.http.post<void>(`${API_URL}/notifications/read-all`, {}); }

  // ---- staff ----
  dashboard(): Observable<DashboardView> { return this.http.get<DashboardView>(`${API_URL}/staff/dashboard`); }
  officers(): Observable<OfficerView[]> { return this.http.get<OfficerView[]>(`${API_URL}/staff/officers`); }
  staffClaims(scope: Scope, status: ClaimStatus | ''): Observable<StaffClaimRow[]> {
    let params = new HttpParams().set('scope', scope);
    if (status) { params = params.set('status', status); }
    return this.http.get<StaffClaimRow[]>(`${API_URL}/staff/claims`, { params });
  }
  staffClaim(claimId: string): Observable<ClaimDetailView> {
    return this.http.get<ClaimDetailView>(`${API_URL}/staff/claims/${claimId}`);
  }
  pickUp(claimId: string) { return this.http.post<ClaimDetailView>(`${API_URL}/staff/claims/${claimId}/pickup`, {}); }
  requestInfo(claimId: string, requestText: string) {
    return this.http.post<ClaimDetailView>(`${API_URL}/staff/claims/${claimId}/request-info`, { requestText });
  }
  assess(claimId: string, assessedAmount: number, notes: string) {
    return this.http.post<ClaimDetailView>(`${API_URL}/staff/claims/${claimId}/assessment`, { assessedAmount, notes });
  }
  decide(claimId: string, decision: 'APPROVED' | 'REJECTED', approvedAmount: number, reason: string) {
    return this.http.post<ClaimDetailView>(`${API_URL}/staff/claims/${claimId}/decision`, { decision, approvedAmount, reason });
  }
  settle(claimId: string, paymentReference: string) {
    return this.http.post<ClaimDetailView>(`${API_URL}/staff/claims/${claimId}/settlement`, { paymentReference });
  }
  reassign(claimId: string, officerId: number) {
    return this.http.post<ClaimDetailView>(`${API_URL}/staff/claims/${claimId}/reassign`, { officerId });
  }
}
