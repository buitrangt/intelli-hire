import { DatePipe } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Api, errorMessage, Page } from './api';

interface Account {
  id: number;
  username: string;
  email: string;
  status: string;
  created_at: string;
  last_login_at?: string;
  locked_reason?: string;
  failed_login_attempts?: number;
  is_super_admin: boolean;
}
interface Role { id: number; name: string; description?: string; is_active: boolean }
interface AssignedRole { role_id: number; role_name: string; expires_at?: string }

const statuses = [
  { value: 'ACTIVE', label: 'Hoạt động' },
  { value: 'INACTIVE', label: 'Ngừng hoạt động' },
  { value: 'LOCKED', label: 'Đã khoá' }
];
const labelStatus = (value: string) => statuses.find(status => status.value === value)?.label ?? 'Chưa xác định';

@Component({
  imports: [RouterLink, DatePipe],
  template: `
    <header class="page-heading">
      <div><h1>Tài khoản</h1><p>Tìm kiếm tài khoản, kiểm tra trạng thái và vai trò.</p></div>
    </header>
    <div class="stack">
      <form class="card filter-row" (submit)="search($event)">
        <label>Tên đăng nhập hoặc email <input type="search" name="search"></label>
        <label>Trạng thái
          <select name="status"><option value="">Tất cả</option>
            @for (status of statuses; track status.value) { <option [value]="status.value">{{ status.label }}</option> }
          </select>
        </label>
        <button class="button secondary" type="reset" (click)="clear()">Đặt lại</button>
        <button class="button primary" type="submit">Tìm tài khoản</button>
      </form>
      @if (loading()) {
        <p class="notice" role="status">Đang tải tài khoản…</p>
      } @else if (error()) {
        <p class="notice danger" role="alert">{{ error() }}</p>
        <div><button class="button secondary" type="button" (click)="load(page)">Thử lại</button></div>
      } @else if (result()?.content?.length) {
        <section class="card table-card" tabindex="0" aria-label="Danh sách tài khoản">
          <table>
            <thead><tr><th>Tài khoản</th><th>Trạng thái</th><th>Đăng nhập gần nhất</th><th>Ngày tạo</th></tr></thead>
            <tbody>
              @for (item of result()?.content; track item.id) {
                <tr>
                  <td><a [routerLink]="['/admin/accounts', item.id]">{{ item.username }}</a><p class="muted">{{ item.email }}</p></td>
                  <td><span class="badge" [attr.data-status]="item.status">{{ label(item.status) }}</span></td>
                  <td>{{ item.last_login_at ? (item.last_login_at | date:'dd/MM/yyyy HH:mm') : '—' }}</td>
                  <td>{{ item.created_at | date:'dd/MM/yyyy' }}</td>
                </tr>
              }
            </tbody>
          </table>
          @if ((result()?.totalPages ?? 0) > 1) {
            <div class="pagination">
              <button class="button secondary" type="button" [disabled]="page === 0" (click)="load(page - 1)">Trang trước</button>
              <span>Trang {{ page + 1 }} / {{ result()?.totalPages }}</span>
              <button class="button secondary" type="button" [disabled]="page + 1 >= (result()?.totalPages ?? 0)" (click)="load(page + 1)">Trang sau</button>
            </div>
          }
        </section>
      } @else {
        <section class="card empty-state"><h2>Không tìm thấy tài khoản</h2><p>Thử đổi từ khoá hoặc đặt lại bộ lọc.</p></section>
      }
    </div>
  `
})
export class AdminAccounts implements OnInit {
  private readonly api = inject(Api);
  private filters: Record<string, string> = {};
  readonly result = signal<Page<Account> | null>(null);
  readonly loading = signal(true);
  readonly error = signal('');
  readonly statuses = statuses;
  readonly label = labelStatus;
  page = 0;

  ngOnInit(): void { void this.load(); }

  search(event: Event): void {
    event.preventDefault();
    const form = new FormData(event.currentTarget as HTMLFormElement);
    this.filters = {};
    for (const key of ['status', 'search']) {
      const value = String(form.get(key) ?? '').trim();
      if (value) this.filters[key] = value;
    }
    void this.load();
  }

  clear(): void { this.filters = {}; void this.load(); }

  async load(page = 0): Promise<void> {
    this.loading.set(true);
    this.error.set('');
    this.page = page;
    try {
      this.result.set(await this.api.request<Page<Account>>('GET', '/admin/accounts', {
        query: { ...this.filters, page, size: 20 }
      }));
    } catch (error) {
      this.error.set(errorMessage(error));
    } finally {
      this.loading.set(false);
    }
  }
}

@Component({
  imports: [RouterLink, DatePipe],
  template: `
    <div class="reading-width">
      <a class="back-link" routerLink="/admin/accounts">← Về danh sách tài khoản</a>
      @if (error()) { <p class="notice danger" role="alert">{{ error() }}</p> }
      @if (notice()) { <p class="notice success" role="status">{{ notice() }}</p> }
      @let item = account();
      @if (loading()) {
        <p class="notice" role="status">Đang tải thông tin tài khoản…</p>
      } @else if (item) {
        <header class="page-heading">
          <div><h1>{{ item.username }}</h1><p>{{ item.email }}</p></div>
          <span class="badge" [attr.data-status]="item.status">{{ label(item.status) }}</span>
        </header>
        <div class="stack">
          <section class="card stack">
            <h2>Thông tin tài khoản</h2>
            <dl class="definition-list">
              <div><dt>Ngày tạo</dt><dd>{{ item.created_at | date:'dd/MM/yyyy' }}</dd></div>
              <div><dt>Đăng nhập gần nhất</dt><dd>{{ item.last_login_at ? (item.last_login_at | date:'dd/MM/yyyy HH:mm') : '—' }}</dd></div>
              <div><dt>Số lần đăng nhập sai</dt><dd>{{ item.failed_login_attempts ?? 0 }}</dd></div>
            </dl>
            @if (item.locked_reason && item.status === 'LOCKED') { <p>Lý do khoá: {{ item.locked_reason }}</p> }
            <div class="actions">
              @if (item.status !== 'ACTIVE') {
                <button class="button primary" type="button" [disabled]="busy()" (click)="status.set('ACTIVE'); statusDialog.showModal()">
                  {{ item.status === 'LOCKED' ? 'Mở khoá' : 'Kích hoạt' }}
                </button>
              }
              @if (item.status !== 'LOCKED') {
                <button class="button secondary danger-action" type="button" [disabled]="busy()"
                        (click)="status.set('LOCKED'); statusDialog.showModal()">Khoá tài khoản</button>
              }
              @if (item.status === 'ACTIVE') {
                <button class="button secondary danger-action" type="button" [disabled]="busy()"
                        (click)="status.set('INACTIVE'); statusDialog.showModal()">Ngừng hoạt động</button>
              }
            </div>
          </section>
          <section class="card stack">
            <h2>Vai trò</h2>
            @if (rolesError()) {
              <p class="notice danger" role="alert">{{ rolesError() }}</p>
              <div><button class="button secondary" type="button" (click)="loadRoles()">Thử lại</button></div>
            } @else if (rolesLoading()) {
              <p class="muted" role="status">Đang tải vai trò…</p>
            } @else {
              @for (role of assigned(); track role.role_id) {
                <div class="cv-entry spread">
                  <div><strong>{{ role.role_name }}</strong>
                    @if (role.expires_at) { <p class="muted">Hết hạn {{ role.expires_at | date:'dd/MM/yyyy HH:mm' }}</p> }
                  </div>
                  <button class="button secondary danger-action" type="button" [disabled]="busy()"
                    (click)="roleToRemove.set(role); roleDialog.showModal()">Gỡ vai trò</button>
                </div>
              } @empty { <p class="muted">Chưa được gán vai trò.</p> }
              @if (available().length) {
                <form class="filter-row" (submit)="assign($event)">
                  <label>Vai trò
                    <select name="role_id" required>
                      <option value="">Chọn vai trò</option>
                      @for (role of available(); track role.id) { <option [value]="role.id">{{ role.name }}</option> }
                    </select>
                  </label>
                  <label>Hết hạn (tuỳ chọn) <input name="expires_at" type="datetime-local"></label>
                  <button class="button primary" type="submit" [disabled]="busy()">Gán vai trò</button>
                </form>
              }
            }
          </section>
        </div>
      } @else {
        <button class="button secondary" type="button" (click)="load()">Thử lại</button>
      }
    </div>
    <dialog #statusDialog aria-labelledby="account-status-title">
      <form class="stack" (submit)="updateStatus($event, statusDialog)">
        <h2 id="account-status-title">{{ statusAction() }} tài khoản?</h2>
        <p>Tài khoản “{{ account()?.username }}” sẽ chuyển sang trạng thái {{ label(status()).toLowerCase() }}.</p>
        @if (status() === 'LOCKED') {
          <label>Lý do khoá <textarea name="reason" rows="3"></textarea></label>
        }
        @if (dialogError()) { <p class="notice danger" role="alert">{{ dialogError() }}</p> }
        <div class="form-actions">
          <button class="button secondary" type="button" autofocus [disabled]="busy()" (click)="closeStatus(statusDialog)">Huỷ</button>
          <button class="button" type="submit" [class.danger-button]="status() !== 'ACTIVE'"
                  [class.primary]="status() === 'ACTIVE'" [disabled]="busy()">{{ statusAction() }}</button>
        </div>
      </form>
    </dialog>
    <dialog #roleDialog aria-labelledby="remove-role-title">
      <form method="dialog" class="stack">
        <h2 id="remove-role-title">Gỡ vai trò?</h2>
        <p>Gỡ vai trò “{{ roleToRemove()?.role_name }}” khỏi tài khoản “{{ account()?.username }}”.</p>
        <div class="form-actions">
          <button class="button secondary" autofocus>Huỷ</button>
          <button class="button danger-button" (click)="removeRole()">Gỡ vai trò</button>
        </div>
      </form>
    </dialog>
  `
})
export class AdminAccountDetail implements OnInit {
  private readonly api = inject(Api);
  private readonly id = inject(ActivatedRoute).snapshot.paramMap.get('id')!;
  readonly account = signal<Account | null>(null);
  readonly assigned = signal<AssignedRole[]>([]);
  readonly roles = signal<Role[]>([]);
  readonly roleToRemove = signal<AssignedRole | null>(null);
  readonly status = signal('');
  readonly loading = signal(true);
  readonly rolesLoading = signal(true);
  readonly busy = signal(false);
  readonly error = signal('');
  readonly rolesError = signal('');
  readonly dialogError = signal('');
  readonly notice = signal('');
  readonly label = labelStatus;

  private get path(): string { return '/admin/accounts/' + encodeURIComponent(this.id); }

  ngOnInit(): void { void this.load(); }

  statusAction(): string {
    return this.status() === 'LOCKED' ? 'Khoá' : this.status() === 'INACTIVE' ? 'Ngừng hoạt động' :
      this.account()?.status === 'LOCKED' ? 'Mở khoá' : 'Kích hoạt';
  }

  available(): Role[] {
    const assignedIds = new Set(this.assigned().map(item => item.role_id));
    return this.roles().filter(role => role.is_active && !assignedIds.has(role.id));
  }

  async load(): Promise<void> {
    this.loading.set(true);
    this.error.set('');
    try {
      this.account.set(await this.api.request<Account>('GET', this.path));
      void this.loadRoles();
    } catch (error) {
      this.error.set(errorMessage(error));
    } finally {
      this.loading.set(false);
    }
  }

  async loadRoles(): Promise<void> {
    this.rolesLoading.set(true);
    this.rolesError.set('');
    try {
      const [assigned, catalogue] = await Promise.all([
        this.api.request<AssignedRole[]>('GET', this.path + '/roles'),
        this.api.request<Page<Role>>('GET', '/admin/roles', { query: { page: 0, size: 50 } })
      ]);
      const pages = await Promise.all(Array.from({ length: Math.max(0, catalogue.totalPages - 1) }, (_, index) =>
        this.api.request<Page<Role>>('GET', '/admin/roles', { query: { page: index + 1, size: 50 } })));
      this.assigned.set(assigned);
      this.roles.set([...catalogue.content, ...pages.flatMap(page => page.content)]);
    } catch (error) {
      this.rolesError.set(errorMessage(error));
    } finally {
      this.rolesLoading.set(false);
    }
  }

  closeStatus(dialog: HTMLDialogElement): void {
    this.dialogError.set('');
    dialog.querySelector('form')?.reset();
    dialog.close();
  }

  async updateStatus(event: Event, dialog: HTMLDialogElement): Promise<void> {
    event.preventDefault();
    if (this.busy()) return;
    const reason = String(new FormData(event.currentTarget as HTMLFormElement).get('reason') ?? '').trim();
    this.busy.set(true);
    this.dialogError.set('');
    this.notice.set('');
    try {
      this.account.set(await this.api.request<Account>('PATCH', this.path + '/status', {
        body: { status: this.status(), reason: reason || undefined }
      }));
      this.closeStatus(dialog);
      this.notice.set('Đã cập nhật trạng thái tài khoản.');
    } catch (error) {
      this.dialogError.set(errorMessage(error));
    } finally {
      this.busy.set(false);
    }
  }

  assign(event: Event): void {
    event.preventDefault();
    const form = new FormData(event.currentTarget as HTMLFormElement);
    const role_id = Number(form.get('role_id'));
    const expires_at = String(form.get('expires_at') ?? '') || undefined;
    if (!role_id) return;
    void this.mutateRole('POST', this.path + '/roles', { role_id, expires_at });
  }

  removeRole(): void {
    const role = this.roleToRemove();
    if (role) void this.mutateRole('DELETE', this.path + '/roles/' + encodeURIComponent(String(role.role_id)));
  }

  private async mutateRole(method: string, path: string, body?: unknown): Promise<void> {
    if (this.busy()) return;
    this.busy.set(true);
    this.rolesError.set('');
    this.notice.set('');
    try {
      await this.api.request(method, path, { body });
      await this.loadRoles();
      if (!this.rolesError()) this.notice.set(method === 'POST' ? 'Đã gán vai trò.' : 'Đã gỡ vai trò.');
    } catch (error) {
      this.rolesError.set(errorMessage(error));
    } finally {
      this.busy.set(false);
    }
  }
}
