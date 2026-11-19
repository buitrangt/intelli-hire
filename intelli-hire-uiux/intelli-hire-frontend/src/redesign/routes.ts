import { inject } from '@angular/core';
import { Router, Routes } from '@angular/router';
import { Api } from './api';

const requireSession = () => inject(Api).session() ? true : inject(Router).parseUrl('/auth/login');
const requireStaff = () => inject(Api).isAdmin() ? true : inject(Router).parseUrl('/questions');

export const routes: Routes = [
  {
    path: 'auth',
    loadComponent: () => import('./auth').then(m => m.AuthLayout),
    children: [
      { path: 'login', data: { mode: 'login' }, loadComponent: () => import('./auth').then(m => m.AuthPage) },
      { path: 'register', data: { mode: 'register' }, loadComponent: () => import('./auth').then(m => m.AuthPage) },
      { path: 'forgot-password', data: { mode: 'forgot' }, loadComponent: () => import('./auth').then(m => m.AuthPage) },
      { path: 'reset-password', data: { mode: 'reset' }, loadComponent: () => import('./auth').then(m => m.AuthPage) },
      { path: 'verify-email', data: { mode: 'verify' }, loadComponent: () => import('./auth').then(m => m.AuthPage) },
      { path: 'callback/:provider', data: { mode: 'callback' }, loadComponent: () => import('./auth').then(m => m.AuthPage) },
      { path: '', pathMatch: 'full', redirectTo: 'login' }
    ]
  },
  {
    path: '',
    canActivate: [requireSession],
    canActivateChild: [requireSession],
    loadComponent: () => import('./workspace').then(m => m.Workspace),
    children: [
      { path: '', pathMatch: 'full', redirectTo: () => inject(Api).home() },
      { path: 'resumes', loadComponent: () => import('./resumes').then(m => m.ResumeLibrary) },
      { path: 'resumes/create', loadComponent: () => import('./resumes').then(m => m.ResumeEditor) },
      { path: 'resumes/:id/edit', loadComponent: () => import('./resumes').then(m => m.ResumeEditor) },
      { path: 'resumes/:id', loadComponent: () => import('./resumes').then(m => m.ResumeDetail) },
      { path: 'job-descriptions', loadComponent: () => import('./job-descriptions').then(m => m.JobDescriptions) },
      { path: 'job-descriptions/practice/:analysisId', loadComponent: () => import('./job-descriptions').then(m => m.JobPractice) },
      { path: 'job-descriptions/:id', loadComponent: () => import('./job-descriptions').then(m => m.JobDescriptionDetail) },
      { path: 'questions', loadComponent: () => import('./question-pages').then(m => m.QuestionList) },
      { path: 'questions/submitted', data: { submitted: true }, loadComponent: () => import('./question-pages').then(m => m.QuestionList) },
      { path: 'questions/create', loadComponent: () => import('./question-pages').then(m => m.QuestionEditor) },
      { path: 'questions/overview', loadComponent: () => import('./question-tools').then(m => m.QuestionTools) },
      { path: 'questions/random-lab', loadComponent: () => import('./question-tools').then(m => m.RandomQuestions) },
      { path: 'questions/bulk-import', canActivate: [requireStaff], loadComponent: () => import('./question-tools').then(m => m.BulkQuestions) },
      { path: 'questions/topics', data: { kind: 'topics' }, loadComponent: () => import('./catalogue-pages').then(m => m.CataloguePage) },
      { path: 'questions/tags', data: { kind: 'tags' }, loadComponent: () => import('./catalogue-pages').then(m => m.CataloguePage) },
      { path: 'questions/difficulties', data: { kind: 'difficulties' }, loadComponent: () => import('./catalogue-pages').then(m => m.CataloguePage) },
      { path: 'questions/articles', loadComponent: () => import('./catalogue-pages').then(m => m.StudyArticles) },
      { path: 'questions/:id/edit', loadComponent: () => import('./question-pages').then(m => m.QuestionEditor) },
      { path: 'questions/:id', loadComponent: () => import('./question-pages').then(m => m.QuestionDetail) },
      { path: 'interviews', loadComponent: () => import('./interview-pages').then(m => m.InterviewList) },
      { path: 'interviews/create', loadComponent: () => import('./interview-pages').then(m => m.InterviewCreate) },
      { path: 'interviews/:id/room', loadComponent: () => import('./interview-room').then(m => m.InterviewRoom) },
      { path: 'interviews/:id/detail', loadComponent: () => import('./interview-room').then(m => m.InterviewDetailPage) },
      { path: 'reports', loadComponent: () => import('./reports').then(m => m.ReportDashboard) },
      { path: 'reports/history', loadComponent: () => import('./reports').then(m => m.ReportHistory) },
      { path: 'reports/:id', loadComponent: () => import('./reports').then(m => m.ReportDetail) },
      { path: 'account/profile', loadComponent: () => import('./account').then(m => m.AccountProfile) },
      { path: 'account/security', loadComponent: () => import('./account').then(m => m.AccountSecurity) },
      { path: 'admin/accounts', canActivate: [requireStaff], loadComponent: () => import('./admin-accounts').then(m => m.AdminAccounts) },
      { path: 'admin/accounts/:id', canActivate: [requireStaff], loadComponent: () => import('./admin-accounts').then(m => m.AdminAccountDetail) },
      { path: 'admin/questions', canActivate: [requireStaff], loadComponent: () => import('./admin-questions').then(m => m.AdminQuestions) }
    ]
  },
  { path: '**', redirectTo: '' }
];
