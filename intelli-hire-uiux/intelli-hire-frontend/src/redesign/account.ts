import { DatePipe } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Api, errorMessage } from './api';
import { startOAuth } from './oauth';

type Profile = Record<string, string | null>;
const personalFields = [
  { key: 'last_name', label: 'Họ', type: 'text', max: 50 },
  { key: 'middle_name', label: 'Tên đệm', type: 'text', max: 50 },
  { key: 'first_name', label: 'Tên', type: 'text', max: 50 },
  { key: 'phone', label: 'Điện thoại', type: 'tel', max: 20 },
  { key: 'birth_of_date', label: 'Ngày sinh', type: 'date' },
  { key: 'gender', label: 'Giới tính', type: 'text', max: 10 },
  { key: 'address', label: 'Địa chỉ', type: 'text', max: 255 }
];
const links = [
  { key: 'avatar_url', label: 'URL ảnh đại diện', type: 'url' },
  { key: 'github_url', label: 'URL GitHub', type: 'url' },
  { key: 'linked_in_url', label: 'URL LinkedIn', type: 'url' }
];

@Component({
  imports: [RouterLink],
  template: `
    <div class="focused">
      <header class="page-heading">
        <div><h1>Hồ sơ</h1><p>Cập nhật thông tin cá nhân và liên kết nghề nghiệp.</p></div>
        <a class="button secondary" routerLink="/account/security">Bảo mật</a>
      </header>
      @if (error()) { <p class="notice danger" role="alert">{{ error() }}</p> }
      @if (notice()) { <p class="notice success" role="status">{{ notice() }}</p> }
      @let item = profile();
      @if (loading()) {
        <p class="notice" role="status">Đang tải hồ sơ…</p>
      } @else if (item) {
        <form class="stack" (submit)="save($event)">
          <section class="card stack">
            <h2>Thông tin cá nhân</h2>
            <div class="form-columns">
              @for (field of personalFields; track field.key) {
                <label>{{ field.label }}
                  <input [name]="field.key" [type]="field.type" [value]="item[field.key] ?? ''"
                         [attr.maxlength]="field.max ?? null">
                </label>
              }
            </div>
          </section>
          <section class="card stack">
            <h2>Liên kết và ảnh đại diện</h2>
            @for (field of links; track field.key) {
              <label>{{ field.label }} <input [name]="field.key" type="url" [value]="item[field.key] ?? ''"></label>
            }
            <div class="form-actions">
              <button class="button primary" type="submit" [disabled]="saving()">{{ saving() ? 'Đang lưu…' : 'Lưu hồ sơ' }}</button>
            </div>
          </section>
        </form>
      } @else {
        <button class="button secondary" type="button" (click)="load()">Thử lại</button>
      }
    </div>
  `
})
export class AccountProfile implements OnInit {
  private readonly api = inject(Api);
  readonly profile = signal<Profile | null>(null);
  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly error = signal('');
  readonly notice = signal('');
  readonly personalFields = personalFields;
  readonly links = links;

  ngOnInit(): void { void this.load(); }

  async load(): Promise<void> {
    this.loading.set(true);
    this.error.set('');
    try {
      this.profile.set(await this.api.request<Profile>('GET', '/profiles/me'));
    } catch (error) {
      this.error.set(errorMessage(error));
    } finally {
      this.loading.set(false);
    }
  }

  async save(event: Event): Promise<void> {
    event.preventDefault();
    if (this.saving()) return;
    const form = new FormData(event.currentTarget as HTMLFormElement);
    const body = Object.fromEntries([...form].map(([key, value]) => [key, String(value).trim()]));
    if (!body['birth_of_date']) delete body['birth_of_date'];
    this.saving.set(true);
    this.notice.set('');
    this.error.set('');
    try {
      this.profile.set(await this.api.request<Profile>('PUT', '/profiles/me', { body }));
      this.notice.set('Đã lưu hồ sơ.');
    } catch (error) {
      this.error.set(errorMessage(error));
    } finally {
      this.saving.set(false);
    }
  }
}

interface Provider { code: string; name: string }
interface LinkedProvider { provider_code: string; provider_name: string; provider_email?: string }
interface Session { id: number; deviceInfo?: string; ipAddress?: string; createdAt: string; expiresAt: string; current: boolean }

@Component({
  imports: [DatePipe, RouterLink],
  template: `
    <div class="reading-width stack">
      <header class="page-heading">
        <div><h1>Bảo mật tài khoản</h1><p>Quản lý mật khẩu, liên kết đăng nhập và phiên hoạt động.</p></div>
        <a class="button secondary" routerLink="/account/profile">Hồ sơ</a>
      </header>

      <section class="card stack">
        <h2>Đổi mật khẩu</h2>
        @if (passwordError()) { <p class="notice danger" role="alert">{{ passwordError() }}</p> }
        @if (passwordSaved()) { <p class="notice success" role="status">Đã đổi mật khẩu.</p> }
        <form class="stack" (submit)="password($event)">
          <label>Mật khẩu hiện tại <input name="currentPassword" type="password" autocomplete="current-password" required></label>
          <label>Mật khẩu mới <input name="newPassword" type="password" autocomplete="new-password" minlength="8" required></label>
          <label>Xác nhận mật khẩu mới <input name="confirmPassword" type="password" autocomplete="new-password" minlength="8" required></label>
          <div class="form-actions"><button class="button primary" type="submit" [disabled]="passwordBusy()">
            {{ passwordBusy() ? 'Đang lưu…' : 'Đổi mật khẩu' }}
          </button></div>
        </form>
      </section>

      <section class="card stack">
        <h2>Liên kết đăng nhập</h2>
        @if (oauthError()) { <p class="notice danger" role="alert">{{ oauthError() }}</p> }
        @if (oauthNotice()) { <p class="notice success" role="status">{{ oauthNotice() }}</p> }
        @if (oauthLoading()) {
          <p class="muted" role="status">Đang tải liên kết…</p>
        } @else if (linked() && providers()) {
          @for (provider of providers(); track provider.code) {
            @let connection = findLink(provider.code);
            <div class="cv-entry spread">
              <div>
                <h3>{{ provider.name }}</h3>
                <p class="muted">{{ connection ? (connection.provider_email || 'Đã liên kết') : 'Chưa liên kết' }}</p>
              </div>
              @if (connection) {
                <button class="button secondary danger-action" type="button" [disabled]="oauthBusy()"
                        (click)="unlinkTarget.set(provider); unlinkDialog.showModal()">Gỡ liên kết</button>
              } @else {
                <button class="button secondary" type="button" [disabled]="oauthBusy()" (click)="link(provider)">Liên kết</button>
              }
            </div>
          } @empty { <p class="muted">Chưa có nhà cung cấp đăng nhập được cấu hình.</p> }
        } @else {
          <div><button class="button secondary" type="button" (click)="loadOAuth()">Thử lại</button></div>
        }
      </section>

      <section class="card stack">
        <div class="spread">
          <h2>Phiên đăng nhập</h2>
          @if (sessions()?.length) {
            <button class="button secondary danger-action" type="button" [disabled]="sessionBusy()"
                    (click)="sessionTarget.set(null); sessionDialog.showModal()">Đăng xuất mọi thiết bị</button>
          }
        </div>
        @if (sessionError()) { <p class="notice danger" role="alert">{{ sessionError() }}</p> }
        @let active = sessions();
        @if (sessionLoading()) {
          <p class="muted" role="status">Đang tải phiên đăng nhập…</p>
        } @else if (active) {
          @for (session of active; track session.id) {
            <div class="cv-entry spread">
              <div class="session-device">
                <h3>{{ session.deviceInfo || 'Thiết bị đăng nhập' }}</h3>
                <p class="muted">{{ session.createdAt | date:'dd/MM/yyyy HH:mm' }} @if (session.ipAddress) { · {{ session.ipAddress }} }</p>
              </div>
              @if (session.current) { <span class="badge">Phiên hiện tại</span> }
              @else {
                <button class="button secondary danger-action" type="button" [disabled]="sessionBusy()"
                        (click)="sessionTarget.set(session); sessionDialog.showModal()">Thu hồi</button>
              }
            </div>
          } @empty { <p class="muted">Chưa có phiên đang hoạt động.</p> }
        } @else {
          <div><button class="button secondary" type="button" (click)="loadSessions()">Thử lại</button></div>
        }
      </section>

      <section class="card stack">
        <h2>Xoá tài khoản</h2>
        <p>Thao tác này xoá vĩnh viễn tài khoản IntelliHire.</p>
        <div><button class="button secondary danger-action" type="button" [disabled]="deleteBusy()"
                     (click)="openDelete(deleteForm, deleteDialog)">Xoá tài khoản</button></div>
      </section>
    </div>

    <dialog #unlinkDialog aria-labelledby="account-unlink-title">
      <form method="dialog" class="stack">
        <h2 id="account-unlink-title">Gỡ liên kết {{ unlinkTarget()?.name }}?</h2>
        <p>Bạn sẽ không thể dùng liên kết này để đăng nhập.</p>
        <div class="form-actions">
          <button class="button secondary" autofocus>Huỷ</button>
          <button class="button danger-button" (click)="unlink()">Gỡ liên kết</button>
        </div>
      </form>
    </dialog>
    <dialog #sessionDialog aria-labelledby="account-session-title">
      <form method="dialog" class="stack">
        <h2 id="account-session-title">{{ sessionTarget() ? 'Thu hồi phiên đăng nhập?' : 'Đăng xuất mọi thiết bị?' }}</h2>
        <p>{{ sessionTarget() ? 'Thiết bị này sẽ cần đăng nhập lại.' : 'Bạn sẽ cần đăng nhập lại trên tất cả thiết bị.' }}</p>
        <div class="form-actions">
          <button class="button secondary" autofocus>Huỷ</button>
          <button class="button danger-button" (click)="revoke()">{{ sessionTarget() ? 'Thu hồi phiên' : 'Đăng xuất mọi thiết bị' }}</button>
        </div>
      </form>
    </dialog>
    <dialog #deleteDialog aria-labelledby="account-delete-title">
      <form #deleteForm class="stack" (submit)="remove($event, deleteDialog)">
        <h2 id="account-delete-title">Xoá vĩnh viễn tài khoản?</h2>
        <p>Nhập mật khẩu để xác nhận. Bạn sẽ mất quyền truy cập vào tài khoản này.</p>
        @if (deleteError()) { <p class="notice danger" role="alert">{{ deleteError() }}</p> }
        <label>Mật khẩu <input name="password" type="password" autocomplete="current-password" required></label>
        <div class="form-actions">
          <button type="button" class="button secondary" autofocus [disabled]="deleteBusy()"
                  (click)="deleteDialog.close()">Huỷ</button>
          <button class="button danger-button" type="submit" [disabled]="deleteBusy()">
            {{ deleteBusy() ? 'Đang xoá…' : 'Xoá tài khoản' }}
          </button>
        </div>
      </form>
    </dialog>
  `
})
export class AccountSecurity implements OnInit {
  private readonly api = inject(Api);
  readonly oauthLoading = signal(true);
  readonly oauthBusy = signal(false);
  readonly oauthError = signal('');
  readonly oauthNotice = signal('');
  readonly providers = signal<Provider[] | null>(null);
  readonly linked = signal<LinkedProvider[] | null>(null);
  readonly unlinkTarget = signal<Provider | null>(null);
  readonly sessions = signal<Session[] | null>(null);
  readonly sessionTarget = signal<Session | null>(null);
  readonly sessionLoading = signal(true);
  readonly sessionBusy = signal(false);
  readonly sessionError = signal('');
  readonly passwordBusy = signal(false);
  readonly passwordError = signal('');
  readonly passwordSaved = signal(false);
  readonly deleteBusy = signal(false);
  readonly deleteError = signal('');

  ngOnInit(): void {
    if (history.state?.linked === true) this.oauthNotice.set('Đã liên kết tài khoản đăng nhập.');
    void this.loadOAuth();
    void this.loadSessions();
  }

  findLink(code: string): LinkedProvider | undefined { return this.linked()?.find(item => item.provider_code === code); }

  async loadOAuth(): Promise<void> {
    this.oauthLoading.set(true);
    this.oauthError.set('');
    try {
      const [providers, linked] = await Promise.all([
        this.api.request<Provider[]>('GET', '/oauth/providers', { public: true }),
        this.api.request<LinkedProvider[]>('GET', '/oauth/me/providers')
      ]);
      this.linked.set(linked);
      const providerCodes = new Set(providers.map(provider => provider.code));
      this.providers.set([...providers, ...linked.filter(item => !providerCodes.has(item.provider_code))
        .map(item => ({ code: item.provider_code, name: item.provider_name }))]);
    } catch (error) {
      this.oauthError.set(errorMessage(error));
    } finally {
      this.oauthLoading.set(false);
    }
  }

  async link(provider: Provider): Promise<void> {
    const accountId = this.api.session()?.account_id;
    if (this.oauthBusy() || !accountId) return;
    this.oauthBusy.set(true);
    this.oauthError.set('');
    this.oauthNotice.set('');
    try {
      await startOAuth(this.api, provider.code, accountId);
    } catch (error) {
      this.oauthError.set(errorMessage(error));
      this.oauthBusy.set(false);
    }
  }

  async unlink(): Promise<void> {
    const provider = this.unlinkTarget();
    if (this.oauthBusy() || !provider) return;
    this.oauthBusy.set(true);
    this.oauthError.set('');
    this.oauthNotice.set('');
    try {
      await this.api.request('DELETE', '/oauth/' + encodeURIComponent(provider.code) + '/unlink');
      this.linked.update(items => items?.filter(item => item.provider_code !== provider.code) ?? []);
      this.oauthNotice.set('Đã gỡ liên kết ' + provider.name + '.');
    } catch (error) {
      this.oauthError.set(errorMessage(error));
    } finally {
      this.oauthBusy.set(false);
    }
  }

  async loadSessions(): Promise<void> {
    this.sessionLoading.set(true);
    this.sessionError.set('');
    try {
      this.sessions.set(await this.api.request<Session[]>('GET', '/auth/sessions'));
    } catch (error) {
      this.sessionError.set(errorMessage(error));
    } finally {
      this.sessionLoading.set(false);
    }
  }

  async revoke(): Promise<void> {
    if (this.sessionBusy()) return;
    const target = this.sessionTarget();
    this.sessionBusy.set(true);
    this.sessionError.set('');
    try {
      if (target) {
        await this.api.request('DELETE', '/auth/sessions/' + encodeURIComponent(String(target.id)));
        this.sessions.update(items => items?.filter(item => item.id !== target.id) ?? []);
      } else {
        await this.api.request('POST', '/auth/logout-all');
        this.api.clearSession();
      }
    } catch (error) {
      this.sessionError.set(errorMessage(error));
    } finally {
      this.sessionBusy.set(false);
    }
  }

  async password(event: Event): Promise<void> {
    event.preventDefault();
    if (this.passwordBusy()) return;
    const element = event.currentTarget as HTMLFormElement;
    const body = Object.fromEntries(new FormData(element));
    this.passwordError.set('');
    this.passwordSaved.set(false);
    if (body['newPassword'] !== body['confirmPassword']) {
      this.passwordError.set('Mật khẩu xác nhận chưa khớp.');
      return;
    }
    this.passwordBusy.set(true);
    try {
      await this.api.request('POST', '/accounts/me/change-password', { body });
      element.reset();
      this.passwordSaved.set(true);
    } catch (error) {
      this.passwordError.set(errorMessage(error));
    } finally {
      this.passwordBusy.set(false);
    }
  }

  openDelete(form: HTMLFormElement, dialog: HTMLDialogElement): void {
    this.deleteError.set('');
    form.reset();
    dialog.showModal();
  }

  async remove(event: Event, dialog: HTMLDialogElement): Promise<void> {
    event.preventDefault();
    if (this.deleteBusy()) return;
    const body = Object.fromEntries(new FormData(event.currentTarget as HTMLFormElement));
    this.deleteError.set('');
    this.deleteBusy.set(true);
    try {
      await this.api.request('DELETE', '/accounts/me', { body });
      dialog.close();
      this.api.clearSession();
    } catch (error) {
      this.deleteError.set(errorMessage(error));
    } finally {
      this.deleteBusy.set(false);
    }
  }
}
