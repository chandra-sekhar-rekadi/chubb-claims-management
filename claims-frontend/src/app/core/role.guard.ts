import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { Role } from '../models/models';
import { AuthService } from './auth.service';

/** roleGuard('OFFICER', 'MANAGER'): anyone else is sent to the home page of their own role. */
export const roleGuard = (...allowed: Role[]): CanActivateFn => () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (auth.isLoggedIn && allowed.includes(auth.role)) { return true; }
  return router.createUrlTree([auth.isStaff ? '/staff/dashboard' : '/policies']);
};
