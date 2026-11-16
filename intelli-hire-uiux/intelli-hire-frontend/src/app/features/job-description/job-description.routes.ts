import { Routes } from '@angular/router';

export const JOB_DESCRIPTION_ROUTES: Routes = [
  {
    path: '',
    loadComponent: () => import('./pages/jd-list/jd-list.component').then(m => m.JdListComponent)
  },
  {
    path: 'practice/:analysisId',
    loadComponent: () => import('./pages/jd-practice/jd-practice.component').then(m => m.JdPracticeComponent)
  },
  {
    path: ':id',
    loadComponent: () => import('./pages/jd-detail/jd-detail.component').then(m => m.JdDetailComponent)
  }
];
