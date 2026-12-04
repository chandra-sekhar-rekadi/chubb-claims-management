import { Routes } from '@angular/router';
import { authGuard } from './core/auth.guard';
import { LoginComponent } from './login/login.component';
import { ShellComponent } from './shell/shell.component';
import { PoliciesComponent } from './policies/policies.component';
import { ClaimListComponent } from './claims/claim-list.component';
import { ClaimIntimationComponent } from './claims/claim-intimation.component';

export const routes: Routes = [
  { path: 'login', component: LoginComponent },
  {
    path: '',
    component: ShellComponent,
    canActivate: [authGuard],
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'policies' },
      { path: 'policies', component: PoliciesComponent },
      { path: 'claims', component: ClaimListComponent },
      { path: 'claims/new', component: ClaimIntimationComponent }
    ]
  },
  { path: '**', redirectTo: '' }
];
