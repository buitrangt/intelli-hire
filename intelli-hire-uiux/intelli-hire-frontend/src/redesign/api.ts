import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { inject, Injectable, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';

interface Tokens {
  access_token: string;
  refresh_token: string;
  account_id: number;
  username: string;
  email: string;
  roles: string[];
}

export interface Page<T> {
  content: T[];
  number: number;
  totalPages: number;
  totalElements: number;
}

type Options = {
  body?: unknown;
  query?: Record<string, string | number | boolean | readonly string[]>;
  public?: boolean;
  blob?: boolean;
};

interface Envelope<T> {
  success: boolean;
  data: T;
  message?: string;
}

const sessionKey = 'intellihire.session';

function restoreSession(): Tokens | null {
  try {
    const tokens = JSON.parse(sessionStorage.getItem(sessionKey) ?? 'null') as Tokens | null;
    return tokens && typeof tokens.access_token === 'string' &&
      typeof tokens.refresh_token === 'string' && Array.isArray(tokens.roles) ? tokens : null;
  } catch {
    return null;
  }
}

@Injectable({ providedIn: 'root' })
export class Api {
  private readonly http = inject(HttpClient);
  private readonly current = signal(restoreSession());
  private refreshPending?: Promise<Tokens>;
  readonly session = this.current.asReadonly();

  isAdmin(): boolean {
    return this.current()?.roles.some(role => /^(ROLE_)?(ADMIN|SUPER_ADMIN)$/.test(role)) ?? false;
  }

  home(): string {
    return this.isAdmin() ? '/admin/accounts' : '/resumes';
  }

  clearSession(): void {
    this.setSession(null);
  }

  async login(identifier: string, password: string): Promise<void> {
    this.setSession(await this.request<Tokens>('POST', '/auth/login', {
      body: { identifier, password }, public: true
    }));
  }

  async oauthLogin(provider: string, code: string, state: string): Promise<void> {
    this.setSession(await this.request<Tokens>('POST', '/oauth/' + encodeURIComponent(provider) + '/callback', {
      body: { code, state }, public: true
    }));
  }

  async logout(): Promise<void> {
    const pending = this.refreshPending;
    if (pending) await pending.catch(() => undefined);
    const tokens = this.current();
    this.setSession(null);
    if (tokens) {
      await this.send('POST', '/auth/logout', {
        body: { refresh_token: tokens.refresh_token }
      }, tokens.access_token);
    }
  }

  async request<T>(method: string, path: string, options: Options = {}): Promise<T> {
    const tokens = options.public ? null : this.current();
    try {
      return await this.send<T>(method, path, options, tokens?.access_token);
    } catch (error) {
      if (!tokens || !(error instanceof HttpErrorResponse) || error.status !== 401) throw error;
      if ([error.error?.code, error.error?.errorCode, error.error?.error_code].includes('AUTH_1009')) {
        if (this.current() === tokens) this.setSession(null);
        throw error;
      }
      const active = this.current();
      if (!active || active.account_id !== tokens.account_id) throw error;
      const renewed = active === tokens ? await this.refresh(tokens) : active;
      return this.send<T>(method, path, options, renewed.access_token);
    }
  }

  private async send<T>(method: string, path: string, options: Options, accessToken?: string): Promise<T> {
    if (!path.startsWith('/') || path.startsWith('//')) throw new Error('Đường dẫn API không hợp lệ.');
    const requestOptions = {
      params: options.query,
      body: options.body,
      headers: accessToken ? { Authorization: 'Bearer ' + accessToken } : undefined
    };
    if (options.blob) {
      const blob = await firstValueFrom(this.http.request(method, '/api/v1' + path, {
        ...requestOptions, responseType: 'blob'
      }));
      return blob as T;
    }
    const response = await firstValueFrom(this.http.request<T | Envelope<T>>(method, '/api/v1' + path, requestOptions));
    if (response && typeof response === 'object' && 'success' in response) {
      const envelope = response as Envelope<T>;
      if (!envelope.success) throw new Error(envelope.message || 'Không thể thực hiện thao tác.');
      return envelope.data;
    }
    return response as T;
  }

  private refresh(tokens: Tokens): Promise<Tokens> {
    if (this.refreshPending) return this.refreshPending;
    this.refreshPending = this.send<Tokens>('POST', '/auth/refresh', {
      body: { refresh_token: tokens.refresh_token }
    }).then(renewed => {
      if (this.current() !== tokens) throw new Error('Phiên đăng nhập đã thay đổi.');
      this.setSession(renewed);
      return renewed;
    }).catch(error => {
      if (this.current() === tokens && error instanceof HttpErrorResponse &&
          [400, 401, 403].includes(error.status)) this.setSession(null);
      throw error;
    }).finally(() => {
      this.refreshPending = undefined;
    });
    return this.refreshPending;
  }

  private setSession(tokens: Tokens | null): void {
    this.current.set(tokens);
    try {
      if (tokens) sessionStorage.setItem(sessionKey, JSON.stringify(tokens));
      else sessionStorage.removeItem(sessionKey);
    } catch {
      // The active tab can continue with its in-memory session.
    }
  }
}

export function errorMessage(error: unknown): string {
  if (error instanceof HttpErrorResponse) {
    if (error.status === 0 || error.status >= 500) return 'Không thể kết nối dịch vụ. Vui lòng thử lại.';
    const message = error.error?.message ?? error.error?.detail;
    if (typeof message === 'string' && message.trim()) return message;
    const fields = error.error?.errors;
    if (Array.isArray(fields)) {
      const messages = fields.map(field => field?.message).filter(message => typeof message === 'string' && message.trim());
      if (messages.length) return messages.join(' ');
    }
    if (error.status === 401) return 'Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.';
    if (error.status === 403) return 'Bạn không có quyền thực hiện thao tác này.';
    if (error.status === 404) return 'Không tìm thấy dữ liệu.';
  }
  return error instanceof Error && !(error instanceof HttpErrorResponse)
    ? error.message : 'Không thể thực hiện thao tác. Vui lòng thử lại.';
}
