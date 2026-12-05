import { ClaimDetails, ClaimStatus, NatureOfLoss, PolicyDetails, Role } from './models';

/** JSON shapes of the V2 workflow API (mirror WorkflowViews.java on the backend). */

export interface StaffClaimRow {
  claimId: string; policyNumber: string; policyHolderName: string; lobName: string;
  natureOfLoss: NatureOfLoss; lossDate: string; approxLossAmount: number; status: ClaimStatus;
  assignedOfficerId: number | null; assignedOfficerName: string | null;
  createdOn: string; ageDays: number; exposure: number;
}

export interface TimelineEntry { fromStatus: string; toStatus: string; note: string; changedByName: string; changedOn: string; }

export interface InfoRequestView {
  requestId: number; requestText: string; requestedByName: string; requestedOn: string;
  responseText: string | null; respondedOn: string | null;
}

export interface AssessmentView { assessedAmount: number; notes: string; assessedByName: string; assessedOn: string; }
export interface DecisionView { decision: 'APPROVED' | 'REJECTED'; approvedAmount: number; reason: string; decidedByName: string; decidedOn: string; }
export interface SettlementView { settledAmount: number; paymentReference: string; settledByName: string; settledOn: string; }

export type ClaimAction = 'PICK_UP' | 'REQUEST_INFO' | 'ASSESS' | 'DECIDE' | 'SETTLE' | 'REASSIGN' | 'RESPOND_INFO';

export interface ClaimDetailView {
  claim: ClaimDetails; policy: PolicyDetails; claimantName: string;
  assignedOfficerId: number | null; assignedOfficerName: string | null;
  timeline: TimelineEntry[]; infoRequests: InfoRequestView[];
  assessment: AssessmentView | null; decision: DecisionView | null; settlement: SettlementView | null;
  allowedActions: ClaimAction[];
}

export interface NotificationItem { id: number; claimId: string; message: string; read: boolean; createdOn: string; }
export interface NotificationsView { unread: number; items: NotificationItem[]; }
export interface OfficerView { userId: number; fullName: string; role: Role; }

export interface Totals { totalClaims: number; unassigned: number; open: number; closed: number; }
export interface StatusCount { status: ClaimStatus; count: number; exposure: number; }
export interface Exposure { openExposure: number; approvedAwaitingSettlement: number; settledToDate: number; }
export interface Slice { label: string; count: number; exposure: number; }
export interface OfficerPerformance {
  userId: number; fullName: string; assigned: number; inProgress: number; awaitingInfo: number;
  closed: number; settled: number; rejected: number; openExposure: number; avgDaysToDecision: number | null;
}
export interface Aging { upTo2Days: number; from3To7Days: number; over7Days: number; }
export interface DashboardView {
  totals: Totals; byStatus: StatusCount[]; exposure: Exposure; exposureByLob: Slice[]; exposureByNature: Slice[];
  team: OfficerPerformance[]; mine: OfficerPerformance | null; aging: Aging;
}

export type Scope = 'UNASSIGNED' | 'MINE' | 'ALL';
