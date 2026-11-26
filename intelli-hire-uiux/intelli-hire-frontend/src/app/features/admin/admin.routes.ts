import { Routes } from '@angular/router';
import { adminAccountsGuard, adminGuard, adminRoleManagementGuard } from '../../core/guards/admin.guard';

export const ADMIN_ROUTES: Routes = [
  {
    path: '',
    pathMatch: 'full',
    canActivate: [adminGuard],
    loadComponent: () => import('./pages/overview/overview.component').then(m => m.AdminOverviewComponent)
  },
  {
    path: 'accounts',
    canActivate: [adminGuard, adminAccountsGuard],
    loadComponent: () => import('./pages/accounts/accounts.component').then(m => m.AdminAccountsComponent)
  },
  {
    path: 'accounts/:id',
    canActivate: [adminGuard, adminAccountsGuard],
    loadComponent: () => import('./pages/account-detail/account-detail.component').then(m => m.AccountDetailComponent)
  },
  {
    path: 'questions',
    canActivate: [adminGuard],
    loadComponent: () => import('./pages/admin-questions/admin-questions.component').then(m => m.AdminQuestionsComponent)
  },
  {
    path: 'reports',
    canActivate: [adminGuard],
    loadComponent: () => import('./pages/reports/reports.component').then(m => m.AdminReportsComponent)
  },
  {
    path: 'reports/:id',
    canActivate: [adminGuard],
    data: { adminReport: true },
    loadComponent: () => import('../reports/pages/report-detail/report-detail.component').then(m => m.ReportDetailComponent)
  },
  {
    path: 'roles',
    canActivate: [adminGuard, adminRoleManagementGuard],
    loadComponent: () => import('./pages/roles/roles.component').then(m => m.RolesComponent)
  }
];
