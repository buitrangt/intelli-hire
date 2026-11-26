import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '../services/auth.service';

export const adminGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (auth.isAdmin) return true;
  return router.createUrlTree(['/resumes']);
};

export const adminRoleManagementGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  return (auth.isSuperAdmin && auth.hasPermission('admin:roles:read')) || router.createUrlTree(['/admin']);
};

export const adminAccountsGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  return auth.hasPermission('admin:accounts:read') || inject(Router).createUrlTree(['/admin']);
};
