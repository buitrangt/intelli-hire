import { Component, inject, OnInit, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink, RouterOutlet } from '@angular/router';
import { Api, errorMessage } from './api';
import { startOAuth, takeOAuthAttempt } from './oauth';

type Mode = 'login' | 'register' | 'forgot' | 'reset' | 'verify' | 'callback';
interface Provider { code: string; name: string }

@Component({
  imports: [RouterLink, RouterOutlet],
  template: `
    <div class="auth-layout">
      <aside class="auth-photo" aria-hidden="true">
        <p>Chuẩn bị cho buổi<br>phỏng vấn tiếp theo.</p>
      </aside>
      <main class="auth-main">
        <a class="wordmark" routerLink="/auth/login">Intelli<span>Hire</span></a>
        <div class="auth-content"><router-outlet /></div>
      </main>
    </div>
  `
})
export class AuthLayout {}

@Component({
  imports: [RouterLink],
  template: `
    <header class="auth-heading">
      <h1>{{ titles[mode] }}</h1>
      @switch (mode) {
        @case ('login') { <p>Đăng nhập để tiếp tục luyện phỏng vấn.</p> }
        @case ('register') { <p>Tạo tài khoản để lưu CV và theo dõi kết quả luyện tập.</p> }
        @case ('forgot') { <p>Nhập email để nhận đường dẫn đặt lại mật khẩu.</p> }
        @case ('reset') { <p>Chọn mật khẩu mới có ít nhất 8 ký tự.</p> }
      }
    </header>

    @if (error()) { <p class="notice danger" role="alert">{{ error() }}</p> }
    @if (notice()) { <p class="notice success" role="status">{{ notice() }}</p> }

    @if ((mode === 'verify' || mode === 'callback') && busy()) {
      <p class="notice" role="status">Đang xác minh thông tin…</p>
    }

    @if (showForm) {
      <form class="stack" (submit)="submit($event)">
        @if (mode === 'login') {
          <label>Tên đăng nhập hoặc email
            <input name="identifier" autocomplete="username" required>
          </label>
        }
        @if (mode === 'register' || mode === 'forgot') {
          <label>Email
            <input name="email" type="email" autocomplete="email" required>
          </label>
        }
        @if (mode === 'register') {
          <label>Tên đăng nhập
            <input name="username" autocomplete="username" minlength="3" maxlength="50" required>
          </label>
          <div class="form-columns">
            <label>Họ <input name="lastName" autocomplete="family-name"></label>
            <label>Tên <input name="firstName" autocomplete="given-name"></label>
          </div>
        }
        @if (mode !== 'forgot') {
          <label>{{ mode === 'reset' ? 'Mật khẩu mới' : 'Mật khẩu' }}
            <input name="password" type="password" [attr.minlength]="mode === 'login' ? null : 8"
                   [attr.autocomplete]="mode === 'login' ? 'current-password' : 'new-password'" required>
          </label>
        }
        @if (mode === 'register' || mode === 'reset') {
          <label>Xác nhận mật khẩu
            <input name="confirmPassword" type="password" autocomplete="new-password" required>
          </label>
        }
        @if (mode === 'login') {
          <a class="align-end" routerLink="/auth/forgot-password">Quên mật khẩu?</a>
        }
        <button class="button primary" type="submit" [disabled]="busy()">{{ busy() ? 'Đang xử lý…' : actions[mode] }}</button>
      </form>
    }

    @if (mode === 'login' && providers().length) {
      <div class="divider"><span>Hoặc</span></div>
      <div class="stack">
        @for (provider of providers(); track provider.code) {
          <button class="button secondary" type="button" [disabled]="busy()"
                  (click)="authorize(provider)">Tiếp tục với {{ provider.name }}</button>
        }
      </div>
    }

    <p class="auth-footer">
      @if (mode === 'login') {
        Chưa có tài khoản? <a routerLink="/auth/register">Đăng ký</a>
      } @else if (!busy()) {
        <a routerLink="/auth/login">Quay lại đăng nhập</a>
      }
    </p>
  `
})
export class AuthPage implements OnInit {
  private readonly api = inject(Api);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  readonly mode = this.route.snapshot.data['mode'] as Mode;
  readonly busy = signal(false);
  readonly error = signal('');
  readonly notice = signal('');
  readonly providers = signal<Provider[]>([]);
  readonly titles: Record<Mode, string> = {
    login: 'Đăng nhập', register: 'Tạo tài khoản', forgot: 'Quên mật khẩu',
    reset: 'Đặt lại mật khẩu', verify: 'Xác minh email', callback: 'Xác nhận đăng nhập'
  };
  readonly actions: Partial<Record<Mode, string>> = {
    login: 'Đăng nhập', register: 'Đăng ký', forgot: 'Gửi liên kết', reset: 'Lưu mật khẩu mới'
  };
  private readonly token = this.route.snapshot.queryParamMap.get('token');

  get showForm(): boolean {
    return !this.notice() && !!this.actions[this.mode] && (this.mode !== 'reset' || !!this.token);
  }

  ngOnInit(): void {
    if (this.mode === 'login' || this.mode === 'register') {
      if (this.api.session()) void this.router.navigateByUrl(this.api.home());
      else if (this.mode === 'login') void this.loadProviders();
    } else if (this.mode === 'verify') {
      void this.run(async () => {
        if (!this.token) throw new Error('Liên kết xác minh thiếu mã xác nhận.');
        await this.api.request('POST', '/auth/verify-email', { body: { token: this.token }, public: true });
        this.notice.set('Email đã được xác minh. Bạn có thể đăng nhập.');
      });
    } else if (this.mode === 'callback') {
      void this.completeOAuth();
    } else if (this.mode === 'reset' && !this.token) {
      this.error.set('Liên kết đặt lại mật khẩu thiếu mã xác nhận. Vui lòng yêu cầu liên kết mới.');
    }
  }

  submit(event: Event): void {
    event.preventDefault();
    const form = new FormData(event.currentTarget as HTMLFormElement);
    const value = (name: string) => String(form.get(name) ?? '');
    void this.run(async () => {
      const password = value('password');
      const confirmPassword = value('confirmPassword');
      if ((this.mode === 'register' || this.mode === 'reset') && password !== confirmPassword) {
        throw new Error('Mật khẩu xác nhận chưa khớp.');
      }
      switch (this.mode) {
        case 'login':
          await this.api.login(value('identifier').trim(), password);
          await this.router.navigateByUrl(this.api.home());
          break;
        case 'register':
          await this.api.request('POST', '/auth/register', { public: true, body: {
            email: value('email').trim(), username: value('username').trim(), password, confirmPassword,
            firstName: value('firstName').trim(), lastName: value('lastName').trim()
          } });
          this.notice.set('Kiểm tra hộp thư để xác minh email và hoàn tất đăng ký.');
          break;
        case 'forgot':
          await this.api.request('POST', '/auth/forgot-password', {
            public: true, body: { email: value('email').trim() }
          });
          this.notice.set('Nếu email đã được đăng ký, bạn sẽ nhận được liên kết đặt lại mật khẩu.');
          break;
        case 'reset':
          await this.api.request('POST', '/auth/reset-password', {
            public: true, body: { token: this.token, new_password: password }
          });
          this.notice.set('Mật khẩu đã được cập nhật. Bạn có thể đăng nhập.');
      }
    });
  }

  authorize(provider: Provider): void {
    void this.run(() => startOAuth(this.api, provider.code));
  }

  private async completeOAuth(): Promise<void> {
    await this.run(async () => {
      const query = this.route.snapshot.queryParamMap;
      const provider = this.route.snapshot.paramMap.get('provider');
      const code = query.get('code');
      const state = query.get('state');
      if (!provider || !code || !state) {
        throw new Error('Không thể xác minh yêu cầu đăng nhập. Vui lòng bắt đầu lại.');
      }
      const attempt = takeOAuthAttempt(provider, state);
      if (attempt.accountId != null) {
        if (attempt.accountId !== this.api.session()?.account_id) throw new Error('Phiên đăng nhập đã thay đổi.');
        await this.api.request('POST', '/oauth/' + encodeURIComponent(provider) + '/link', { body: { code, state } });
        await this.router.navigate(['/account/security'], { state: { linked: true }, replaceUrl: true });
        return;
      }
      await this.api.oauthLogin(provider, code, state);
      await this.router.navigateByUrl(this.api.home(), { replaceUrl: true });
    });
  }

  private async loadProviders(): Promise<void> {
    try {
      this.providers.set(await this.api.request<Provider[]>('GET', '/oauth/providers', { public: true }));
    } catch {
      // Password sign-in remains available if OAuth providers cannot be loaded.
    }
  }

  private async run(operation: () => Promise<unknown>): Promise<void> {
    if (this.busy()) return;
    this.busy.set(true);
    this.error.set('');
    try {
      await operation();
    } catch (error) {
      this.error.set(errorMessage(error));
    } finally {
      this.busy.set(false);
    }
  }
}
