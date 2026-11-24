import { TestBed } from '@angular/core/testing';
import {
  HttpClient,
  HttpErrorResponse,
  provideHttpClient,
  withInterceptors
} from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting
} from '@angular/common/http/testing';
import { Router } from '@angular/router';
import { MatSnackBar } from '@angular/material/snack-bar';
import { throwError } from 'rxjs';
import { authInterceptor } from './auth.interceptor';
import { errorInterceptor } from './error.interceptor';
import { AuthService } from '../services/auth.service';
import { IdleService } from '../services/idle.service';

describe('authInterceptor — SESSION_INACTIVE handling', () => {
  let http: HttpClient;
  let httpMock: HttpTestingController;
  let authSpy: jasmine.SpyObj<AuthService>;
  let idleSpy: jasmine.SpyObj<IdleService>;
  let routerSpy: jasmine.SpyObj<Router>;
  let snackBarSpy: jasmine.SpyObj<MatSnackBar>;
  let sessionVersion: number;

  beforeEach(() => {
    authSpy = jasmine.createSpyObj('AuthService', ['logout', 'refreshTokens'], {
      isLoggedIn: true,
      accessToken: 'test-token',
      refreshToken: 'refresh-token',
      currentUser: { accountId: 1 }
    });
    idleSpy = jasmine.createSpyObj('IdleService', ['resetTimer', 'stop']);
    routerSpy = jasmine.createSpyObj('Router', ['navigate']);
    snackBarSpy = jasmine.createSpyObj('MatSnackBar', ['open']);
    sessionVersion = 1;
    Object.defineProperty(authSpy, 'sessionVersion', { get: () => sessionVersion });

    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor, errorInterceptor])),
        provideHttpClientTesting(),
        { provide: AuthService, useValue: authSpy },
        { provide: IdleService, useValue: idleSpy },
        { provide: Router, useValue: routerSpy },
        { provide: MatSnackBar, useValue: snackBarSpy }
      ]
    });

    http = TestBed.inject(HttpClient);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('SESSION_INACTIVE 401 calls logout without attempting refresh', () => {
    http.get('/api/test').subscribe({ error: () => {} });

    const req = httpMock.expectOne('/api/test');
    req.flush(
      { code: 'AUTH_1009', message: 'Session expired due to inactivity' },
      { status: 401, statusText: 'Unauthorized' }
    );

    expect(authSpy.logout).toHaveBeenCalledTimes(1);
    expect(authSpy.refreshTokens).not.toHaveBeenCalled();
    expect(idleSpy.stop).toHaveBeenCalledTimes(1);
  });

  it('non-SESSION_INACTIVE 401 attempts token refresh', () => {
    authSpy.refreshTokens.and.returnValue(
      throwError(() => new HttpErrorResponse({ status: 401 }))
    );

    http.get('/api/test').subscribe({ error: () => {} });

    const req = httpMock.expectOne('/api/test');
    req.flush(
      { code: 'AUTH_1001', message: 'Invalid credentials' },
      { status: 401, statusText: 'Unauthorized' }
    );

    expect(authSpy.refreshTokens).toHaveBeenCalledTimes(1);
  });

  it('sends login, registration, and OAuth callback without the previous session', () => {
    authSpy.refreshTokens.and.returnValue(throwError(() => new HttpErrorResponse({ status: 401 })));
    for (const path of ['/v1/auth/login', '/v1/auth/register', '/v1/oauth/google/callback']) {
      http.post(`/api${path}`, {}).subscribe({ error: () => {} });
      const req = httpMock.expectOne(`/api${path}`);
      expect(req.request.headers.has('Authorization')).withContext(path).toBeFalse();
      expect(req.request.headers.has('X-User-Id')).withContext(path).toBeFalse();
      req.flush({ code: 'AUTH_1001' }, { status: 401, statusText: 'Unauthorized' });
    }

    expect(authSpy.refreshTokens).not.toHaveBeenCalled();
    expect(authSpy.logout).not.toHaveBeenCalled();
  });

  it('sends logout once even when the access token is about to expire', () => {
    const exp = Math.floor(Date.now() / 1000) + 10;
    const token = `header.${btoa(JSON.stringify({ exp }))}.signature`;
    (Object.getOwnPropertyDescriptor(authSpy, 'accessToken')?.get as jasmine.Spy).and.returnValue(token);
    authSpy.refreshTokens.and.returnValue(throwError(() => new HttpErrorResponse({ status: 401 })));

    http.post('/api/v1/auth/logout', {}).subscribe({ error: () => {} });
    const req = httpMock.expectOne('/api/v1/auth/logout');
    expect(req.request.headers.get('Authorization')).toBe(`Bearer ${token}`);
    req.flush({ code: 'AUTH_1009' }, { status: 401, statusText: 'Unauthorized' });

    expect(authSpy.refreshTokens).not.toHaveBeenCalled();
    expect(authSpy.logout).not.toHaveBeenCalled();
    expect(snackBarSpy.open).not.toHaveBeenCalled();
  });

  it('ignores a late inactivity response from a session the user has left', () => {
    http.get('/api/test').subscribe({ error: () => {} });
    const req = httpMock.expectOne('/api/test');
    sessionVersion++;
    req.flush({ code: 'AUTH_1009' }, { status: 401, statusText: 'Unauthorized' });

    expect(idleSpy.stop).not.toHaveBeenCalled();
    expect(authSpy.logout).not.toHaveBeenCalled();
    expect(snackBarSpy.open).not.toHaveBeenCalled();
  });
});

describe('AuthService — logout during refresh', () => {
  it('cancels the previous session refresh when the user logs out', () => {
    localStorage.setItem('access_token', 'old-access-token');
    localStorage.setItem('refresh_token', 'old-refresh-token');
    try {
      TestBed.configureTestingModule({
        providers: [
          provideHttpClient(withInterceptors([authInterceptor])),
          provideHttpClientTesting(),
          { provide: Router, useValue: jasmine.createSpyObj('Router', ['navigate']) },
          { provide: IdleService, useValue: jasmine.createSpyObj('IdleService', ['resetTimer', 'stop']) }
        ]
      });
      const auth = TestBed.inject(AuthService);
      const httpMock = TestBed.inject(HttpTestingController);

      auth.refreshTokens().subscribe();
      const refresh = httpMock.expectOne('/api/v1/auth/refresh');
      auth.logout();
      httpMock.expectOne('/api/v1/auth/logout').flush(null);

      expect(refresh.cancelled).toBeTrue();
      expect(auth.accessToken).toBeNull();
      expect(auth.refreshToken).toBeNull();
      httpMock.verify();
    } finally {
      localStorage.removeItem('access_token');
      localStorage.removeItem('refresh_token');
    }
  });
});
