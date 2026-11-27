// src/app/core/services/auth.service.ts
import { Injectable } from '@angular/core';
import { Router } from '@angular/router';
import { HttpClient } from '@angular/common/http';
import { BehaviorSubject, Observable, Subject, share, tap, finalize, takeUntil, defer, from, switchMap } from 'rxjs';
import { ApiService } from './api.service';
import { AuthUser, LoginRequest, LoginResponse, LoginSession, OAuthProvider, RegisterRequest, RegisterResponse } from '../models/auth.model';
import { environment } from '../../../environments/environment';

const ACCESS_TOKEN_KEY = 'access_token';
const REFRESH_TOKEN_KEY = 'refresh_token';
const AUTH_USER_KEY = 'auth_user';
const OAUTH_TRANSACTION_KEY = 'oauth_transaction';
const OAUTH_LINK_RESULT_KEY = 'oauth_link_result';

type OAuthMode = 'login' | 'link';
interface OAuthTransaction {
  provider: string;
  mode: OAuthMode;
  state: string;
  verifier: string;
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private currentUserSubject = new BehaviorSubject<AuthUser | null>(this.loadUser());
  currentUser$ = this.currentUserSubject.asObservable();
  private refreshInProgress$: Observable<LoginResponse> | null = null;
  private readonly sessionChanged$ = new Subject<void>();
  private sessionRevision = 0;

  constructor(private api: ApiService, private router: Router, private http: HttpClient) {}

  get isLoggedIn(): boolean { return !!this.currentUserSubject.value; }
  get currentUser(): AuthUser | null { return this.currentUserSubject.value; }
  get accessToken(): string | null { return AuthService.read(ACCESS_TOKEN_KEY); }
  get refreshToken(): string | null { return AuthService.read(REFRESH_TOKEN_KEY); }
  get sessionVersion(): number { return this.sessionRevision; }
  get isAdmin(): boolean { return this.currentUser?.roles.some(r => r === 'ROLE_ADMIN' || r === 'ROLE_SUPER_ADMIN' || r === 'ADMIN' || r === 'SUPER_ADMIN') ?? false; }
  get isSuperAdmin(): boolean { return this.currentUser?.roles.some(r => r === 'ROLE_SUPER_ADMIN' || r === 'SUPER_ADMIN') ?? false; }

  hasPermission(permission: string): boolean {
    return this.currentUser?.permissions?.includes(permission) ?? false;
  }

  /**
   * `remember` true keeps the session across browser restarts (localStorage);
   * false keeps it only until the browser tab/window closes (sessionStorage).
   * The password is never stored either way.
   */
  login(request: LoginRequest, remember = true): Observable<LoginResponse> {
    return this.api.post<LoginResponse>('/v1/auth/login', request).pipe(
      tap(res => this.startSession(res, remember))
    );
  }

  register(request: RegisterRequest): Observable<RegisterResponse> {
    return this.api.post<RegisterResponse>('/v1/auth/register', request);
  }

  logout(): void {
    const rt = this.refreshToken;
    if (rt) {
      this.api.post<void>('/v1/auth/logout', { refresh_token: rt }).subscribe({ error: () => {} });
    }
    this.finishLogout();
  }

  listSessions(): Observable<LoginSession[]> {
    return this.api.get<LoginSession[]>('/v1/auth/sessions');
  }

  revokeSession(session: LoginSession): Observable<void> {
    return this.api.delete<void>(`/v1/auth/sessions/${session.id}`).pipe(
      tap(() => { if (session.current) this.finishLogout(); })
    );
  }

  logoutAll(): Observable<void> {
    return this.api.post<void>('/v1/auth/logout-all', {}).pipe(tap(() => this.finishLogout()));
  }

  private finishLogout(): void {
    this.clearSession();
    this.router.navigate(['/auth/login']);
  }

  refreshTokens(): Observable<LoginResponse> {
    if (this.refreshInProgress$) return this.refreshInProgress$;
    this.refreshInProgress$ = this.api.post<LoginResponse>('/v1/auth/refresh', { refresh_token: this.refreshToken }).pipe(
      takeUntil(this.sessionChanged$),
      tap(res => this.saveSession(res)),
      finalize(() => { this.refreshInProgress$ = null; }),
      share()
    );
    return this.refreshInProgress$;
  }

  changePassword(currentPassword: string, newPassword: string, confirmPassword: string): Observable<void> {
    return this.http.post<void>(
      `${environment.apiUrl}/v1/accounts/me/change-password`,
      { currentPassword, newPassword, confirmPassword }
    );
  }

  forgotPassword(email: string): Observable<void> {
    return this.api.post<void>('/v1/auth/forgot-password', { email });
  }

  resetPassword(token: string, newPassword: string): Observable<void> {
    return this.api.post<void>('/v1/auth/reset-password', { token, new_password: newPassword });
  }

  verifyEmail(token: string): Observable<void> {
    return this.api.post<void>('/v1/auth/verify-email', { token });
  }

  resendVerification(email: string): Observable<void> {
    return this.api.post<void>('/v1/auth/resend-verification', { email });
  }

  getOAuthProviders(): Observable<OAuthProvider[]> {
    return this.api.get<OAuthProvider[]>('/v1/oauth/providers');
  }

  startOAuth(provider: string, mode: OAuthMode): Observable<unknown> {
    return defer(() => {
      const toHex = (bytes: Uint8Array) =>
        Array.from(bytes, value => value.toString(16).padStart(2, '0')).join('');
      const verifier = toHex(crypto.getRandomValues(new Uint8Array(32)));
      const digest = crypto.subtle.digest('SHA-256', new TextEncoder().encode(verifier));
      return from(digest).pipe(switchMap(hash => {
        const challenge = toHex(new Uint8Array(hash));
        const path = `/v1/oauth/${provider}`;
        const request = mode === 'link'
          ? this.api.post<{ authorization_url: string; state: string }>(`${path}/link/start?challenge=${challenge}`, null)
          : this.api.get<{ authorization_url: string; state: string }>(`${path}/authorize`, { challenge });
        return request.pipe(tap(({ authorization_url, state }) => {
          const transaction: OAuthTransaction = { provider, mode, state, verifier };
          sessionStorage.setItem(OAUTH_TRANSACTION_KEY, JSON.stringify(transaction));
          window.location.assign(authorization_url);
        }));
      }));
    });
  }

  takeOAuthTransaction(provider: string | null, state: string | null): OAuthTransaction | null {
    const saved = sessionStorage.getItem(OAUTH_TRANSACTION_KEY);
    if (!saved) return null;
    const transaction: OAuthTransaction = JSON.parse(saved);
    if (transaction.provider !== provider || transaction.state !== state) return null;
    sessionStorage.removeItem(OAUTH_TRANSACTION_KEY);
    return transaction;
  }

  handleOAuthCallback(transaction: OAuthTransaction, code: string): Observable<unknown> {
    const { provider, mode, state, verifier } = transaction;
    if (mode === 'link') {
      return this.api.post<void>(`/v1/oauth/${provider}/link`, { code, state, verifier });
    }
    return this.api.post<LoginResponse>(`/v1/oauth/${provider}/callback`, { code, state, verifier }).pipe(
      tap(res => this.startSession(res))
    );
  }

  finishOAuthLink(message: string, success: boolean): void {
    sessionStorage.setItem(OAUTH_LINK_RESULT_KEY, JSON.stringify({ message, success }));
    void this.router.navigate(['/account/security'], { replaceUrl: true });
  }

  takeOAuthLinkResult(): { message: string; success: boolean } | null {
    const result = sessionStorage.getItem(OAUTH_LINK_RESULT_KEY);
    if (!result) return null;
    sessionStorage.removeItem(OAUTH_LINK_RESULT_KEY);
    return JSON.parse(result);
  }

  private startSession(res: LoginResponse, remember?: boolean): void {
    this.sessionRevision++;
    this.sessionChanged$.next();
    this.saveSession(res, remember);
  }

  /** Reads from the session store first, then the persistent one, so sessions saved before "remember me" existed still work. */
  private static read(key: string): string | null {
    try { return sessionStorage.getItem(key) ?? localStorage.getItem(key); } catch { return null; }
  }

  /**
   * An explicit `remember` choice (login) wins. Otherwise (token refresh, OAuth) keep the store
   * that already holds the refresh token, defaulting to persistent.
   */
  private saveSession(res: LoginResponse, remember?: boolean): void {
    const keepAcrossRestarts = remember ?? !sessionStorage.getItem(REFRESH_TOKEN_KEY);
    const target = keepAcrossRestarts ? localStorage : sessionStorage;
    const other = keepAcrossRestarts ? sessionStorage : localStorage;
    const claims = this.readAccessTokenClaims(res.access_token);
    const roles = claims.roles ?? claims.authorities;
    const user: AuthUser = {
      accountId: res.account_id,
      email: res.email,
      username: res.username,
      roles: roles?.length ? roles : (res.roles ?? []),
      permissions: claims.permissions ?? []
    };
    other.removeItem(ACCESS_TOKEN_KEY);
    other.removeItem(REFRESH_TOKEN_KEY);
    other.removeItem(AUTH_USER_KEY);
    target.setItem(ACCESS_TOKEN_KEY, res.access_token);
    target.setItem(REFRESH_TOKEN_KEY, res.refresh_token);
    target.setItem(AUTH_USER_KEY, JSON.stringify(user));
    this.currentUserSubject.next(user);
  }

  private readAccessTokenClaims(token: string): { roles?: string[]; authorities?: string[]; permissions?: string[] } {
    try {
      return JSON.parse(atob(token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')));
    } catch {
      return {};
    }
  }

  private clearSession(): void {
    sessionStorage.removeItem(OAUTH_TRANSACTION_KEY);
    sessionStorage.removeItem(OAUTH_LINK_RESULT_KEY);
    this.sessionRevision++;
    this.sessionChanged$.next();
    for (const store of [localStorage, sessionStorage]) {
      store.removeItem(ACCESS_TOKEN_KEY);
      store.removeItem(REFRESH_TOKEN_KEY);
      store.removeItem(AUTH_USER_KEY);
    }
    this.currentUserSubject.next(null);
  }

  private loadUser(): AuthUser | null {
    try {
      const raw = AuthService.read(AUTH_USER_KEY);
      if (!raw) return null;
      const user: AuthUser = JSON.parse(raw);
      const token = AuthService.read(ACCESS_TOKEN_KEY);
      if (token) user.permissions = this.readAccessTokenClaims(token).permissions ?? [];
      return user;
    } catch { return null; }
  }
}
