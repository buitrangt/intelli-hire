import { HttpInterceptorFn, HttpRequest, HttpHandlerFn, HttpErrorResponse } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, switchMap, tap, throwError } from 'rxjs';
import { AuthService } from '../services/auth.service';
import { IdleService } from '../services/idle.service';
import { SUPPRESS_ERROR_NOTIFICATION } from './error.interceptor';

const PUBLIC_AUTH_PATH = /\/v1\/(?:auth\/(?:login|register|refresh|forgot-password|reset-password|verify-email|resend-verification)|oauth\/(?:providers|[^/]+\/(?:authorize|callback)))$/;

/** Returns true if the JWT token is expired or will expire within the next 30 seconds. */
function isTokenExpired(token: string): boolean {
  try {
    const payload = JSON.parse(atob(token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')));
    const expMs = payload['exp'] * 1000;
    return Date.now() >= expMs - 30_000;
  } catch {
    return false;
  }
}

export const authInterceptor: HttpInterceptorFn = (req: HttpRequest<unknown>, next: HttpHandlerFn) => {
  const [path] = req.url.split(/[?#]/, 1);
  if (PUBLIC_AUTH_PATH.test(path)) return next(req);

  const auth = inject(AuthService);
  const token = auth.accessToken;
  const isLogout = path.endsWith('/v1/auth/logout');
  if (isLogout) req.context.set(SUPPRESS_ERROR_NOTIFICATION, () => true);
  if (!token) return next(req);

  const addAuthHeaders = (r: HttpRequest<unknown>, token: string, accountId?: number) => {
    const headers: Record<string, string> = { Authorization: `Bearer ${token}` };
    if (accountId != null) {
      headers['X-User-Id'] = String(accountId);
    }
    return r.clone({ setHeaders: headers });
  };

  const authReq = addAuthHeaders(req, token, auth.currentUser?.accountId);
  if (isLogout) return next(authReq);

  const idle = inject(IdleService);
  const sessionVersion = auth.sessionVersion;
  const isCurrentSession = () => auth.sessionVersion === sessionVersion;
  req.context.set(SUPPRESS_ERROR_NOTIFICATION, () => !isCurrentSession());

  const refreshAndSend = () => auth.refreshTokens().pipe(
    catchError(refreshErr => {
      if (isCurrentSession()) auth.logout();
      return throwError(() => refreshErr);
    }),
    switchMap(res => next(addAuthHeaders(req, res.access_token, auth.currentUser?.accountId)))
  );

  const response$ = auth.refreshToken && isTokenExpired(token)
    ? refreshAndSend()
    : next(authReq).pipe(catchError((err: HttpErrorResponse) => {
      if (err.status === 401 && err.error?.code !== 'AUTH_1009' && isCurrentSession() && auth.refreshToken) {
        return refreshAndSend();
      }
      return throwError(() => err);
    }));

  return response$.pipe(
    tap({ next: () => { if (isCurrentSession() && auth.isLoggedIn) idle.resetTimer(); } }),
    catchError((err: HttpErrorResponse) => {
      if (err.status === 401 && isCurrentSession()) {
        idle.stop();
        auth.logout();
      }
      return throwError(() => err);
    })
  );
};
