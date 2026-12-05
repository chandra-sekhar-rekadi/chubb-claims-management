import { Routes } from '@angular/router';
import { authGuard } from './core/auth.guard';
import { roleGuard } from './core/role.guard';
import { LoginComponent } from './login/login.component';
import { ShellComponent } from './shell/shell.component';
import { PoliciesComponent } from './policies/policies.component';
import { ClaimListComponent } from './claims/claim-list.component';
import { ClaimIntimationComponent } from './claims/claim-intimation.component';
import { ClaimTrackComponent } from './claims/claim-track.component';
import { NotificationsComponent } from './notifications/notifications.component';
import { StaffDashboardComponent } from './staff/staff-dashboard.component';
import { StaffQueueComponent } from './staff/staff-queue.component';
import { StaffClaimComponent } from './staff/staff-claim.component';

const customer = [roleGuard('CLAIMANT')];
const staff = [roleGuard('OFFICER', 'MANAGER')];

export const routes: Routes = [
  { path: 'login', component: LoginComponent },
  {
    path: '',
    component: ShellComponent,
    canActivate: [authGuard],
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'policies' },

      // customer (claimant)
      { path: 'policies', component: PoliciesComponent, canActivate: customer },
      { path: 'claims', component: ClaimListComponent, canActivate: customer },
      { path: 'claims/new', component: ClaimIntimationComponent, canActivate: customer },   // must stay above :claimId
      { path: 'claims/:claimId', component: ClaimTrackComponent, canActivate: customer },

      // claims staff
      { path: 'staff/dashboard', component: StaffDashboardComponent, canActivate: staff },
      { path: 'staff/claims', component: StaffQueueComponent, canActivate: staff },
      { path: 'staff/claims/:claimId', component: StaffClaimComponent, canActivate: staff },

      // everyone
      { path: 'notifications', component: NotificationsComponent }
    ]
  },
  { path: '**', redirectTo: '' }
];
