import { Component, DestroyRef, ElementRef, OnInit, ViewChild, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { filter, finalize, forkJoin, switchMap } from 'rxjs';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule, FormBuilder, FormGroup, Validators } from '@angular/forms';
import { ProfileService } from '../../../../core/services/profile.service';
import { AuthService } from '../../../../core/services/auth.service';
import { PasswordStatus } from '../../../../core/models/profile.model';
import { LinkedOAuthProvider, LoginSession } from '../../../../core/models/auth.model';
import { ConfirmDialogComponent } from '../../../../shared/components/confirm-dialog/confirm-dialog.component';
import { LoadingSpinnerComponent } from '../../../../shared/components/loading-spinner/loading-spinner.component';

@Component({
  selector: 'app-security',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, MatDialogModule, LoadingSpinnerComponent],
  templateUrl: './security.component.html',
  styleUrl: './security.component.scss'
})
export class SecurityComponent implements OnInit {
  private destroyRef = inject(DestroyRef);

  readonly providers = [{ code: 'google', name: 'Google' }, { code: 'github', name: 'GitHub' }];
  linkedProviders: LinkedOAuthProvider[] = [];
  availableProviders: string[] = [];
  passwordStatus: PasswordStatus | null = null;
  providerBusy = '';
  loading = false;
  error = '';
  success = '';

  @ViewChild('sessionsHeading') private sessionsHeading!: ElementRef<HTMLHeadingElement>;
  sessions: LoginSession[] = [];
  sessionsLoading = false;
  sessionsLoadError = false;
  sessionAction: number | 'all' | null = null;
  sessionError = '';
  sessionSuccess = '';

  pwForm: FormGroup;
  pwSaving = false;
  pwError = '';
  pwSuccess = '';
  showCurrent = false;
  showNew = false;
  showConfirm = false;

  constructor(
    private profileService: ProfileService,
    private auth: AuthService,
    private fb: FormBuilder,
    private dialog: MatDialog
  ) {
    this.pwForm = this.fb.group({
      currentPassword: ['', Validators.required],
      newPassword: ['', [Validators.required, Validators.minLength(8)]],
      confirmPassword: ['', Validators.required]
    });
  }

  ngOnInit(): void {
    this.loadSettings();
    this.loadSessions();
    const result = this.auth.takeOAuthLinkResult();
    if (result) {
      if (result.success) this.success = result.message;
      else this.error = result.message;
    }
  }

  loadSessions(): void {
    this.sessionsLoading = true;
    this.sessionsLoadError = false;
    this.sessionError = '';
    this.auth.listSessions().pipe(
      finalize(() => this.sessionsLoading = false),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe({
      next: sessions => this.sessions = sessions.sort((a, b) => Number(b.current) - Number(a.current)),
      error: () => {
        this.sessionsLoadError = true;
        this.sessionError = 'Không thể tải danh sách phiên đăng nhập.';
      }
    });
  }

  confirmSessionLogout(session?: LoginSession): void {
    if (this.sessionAction !== null || this.sessionsLoading) return;

    const title = session ? 'Đăng xuất phiên này?' : 'Đăng xuất tất cả phiên?';
    const message = session?.current
      ? 'Bạn sẽ được đưa về màn hình đăng nhập.'
      : session
        ? `Phiên trên ${this.sessionDevice(session.deviceInfo)} sẽ cần đăng nhập lại khi mã truy cập hết hạn.`
        : 'Bạn sẽ phải đăng nhập lại trên mọi thiết bị, kể cả thiết bị này.';

    this.dialog.open(ConfirmDialogComponent, {
      autoFocus: '.btn-cancel',
      data: { title, message, confirmLabel: session ? 'Đăng xuất' : 'Đăng xuất tất cả' }
    }).afterClosed().pipe(
      filter(confirmed => confirmed === true),
      switchMap(() => {
        this.sessionAction = session?.id ?? 'all';
        this.sessionError = '';
        this.sessionSuccess = '';
        return session ? this.auth.revokeSession(session) : this.auth.logoutAll();
      }),
      finalize(() => this.sessionAction = null),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe({
      next: () => {
        if (session && !session.current) {
          this.sessionsHeading.nativeElement.focus();
          this.sessions = this.sessions.filter(item => item.id !== session.id);
          this.sessionSuccess = 'Đã thu hồi phiên đăng nhập.';
        }
      },
      error: () => this.sessionError = session
        ? 'Không thể đăng xuất phiên này. Vui lòng thử lại.'
        : 'Không thể đăng xuất tất cả phiên. Vui lòng thử lại.'
    });
  }

  sessionDevice(info?: string | null): string {
    if (!info?.trim()) return 'Thiết bị không xác định';

    const browser = [
      [/Edg(?:A|iOS)?\//, 'Edge'],
      [/OPR\/|Opera/, 'Opera'],
      [/Firefox\/|FxiOS\//, 'Firefox'],
      [/Chrome\/|CriOS\//, 'Chrome'],
      [/Safari\//, 'Safari']
    ] as const;
    const system = [
      [/Android/, 'Android'],
      [/iPhone|iPad|iPod/, 'iOS'],
      [/Windows/, 'Windows'],
      [/Macintosh|Mac OS X/, 'macOS'],
      [/Linux/, 'Linux']
    ] as const;
    const label = [browser, system].map(options => options.find(([pattern]) => pattern.test(info))?.[1])
      .filter(Boolean).join(' · ');

    return label || (info.startsWith('Mozilla/') ? 'Thiết bị không xác định' : info);
  }

  loadSettings(): void {
    this.loading = true;
    this.error = '';
    forkJoin({
      linked: this.profileService.getLinkedProviders(),
      available: this.auth.getOAuthProviders(),
      password: this.profileService.getPasswordStatus()
    }).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: ({ linked, available, password }) => {
        this.linkedProviders = linked;
        this.availableProviders = available.map(provider => provider.code);
        this.passwordStatus = password;
        this.loading = false;
      },
      error: () => {
        this.error = 'Không thể tải cài đặt bảo mật.';
        this.loading = false;
      }
    });
  }

  linkedProvider(code: string): LinkedOAuthProvider | undefined {
    return this.linkedProviders.find(provider => provider.provider_code === code);
  }

  canUnlink(code: string): boolean {
    if (this.passwordStatus?.can_sign_in_with_password) return true;
    if (this.passwordStatus?.has_password) return false;
    return this.linkedProviders.some(provider => provider.provider_code !== code &&
      this.availableProviders.includes(provider.provider_code));
  }

  link(provider: string): void {
    this.providerBusy = provider;
    this.error = '';
    this.success = '';
    this.auth.startOAuth(provider, 'link').pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      error: err => {
        this.error = err?.error?.message ?? 'Không thể mở trang xác thực.';
        this.providerBusy = '';
      }
    });
  }

  unlink(provider: string, providerName: string): void {
    if (this.providerBusy || !this.canUnlink(provider)) return;

    this.dialog.open(ConfirmDialogComponent, {
      autoFocus: '.btn-cancel',
      data: {
        title: `Gỡ liên kết ${providerName}?`,
        message: `Bạn sẽ không thể dùng ${providerName} để đăng nhập vào tài khoản IntelliHire này cho đến khi liên kết lại.`,
        confirmLabel: 'Gỡ liên kết'
      }
    }).afterClosed().pipe(
      filter(confirmed => confirmed === true),
      switchMap(() => {
        this.providerBusy = provider;
        this.error = '';
        this.success = '';
        return this.profileService.unlinkProvider(provider);
      }),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe({
      next: () => {
        this.linkedProviders = this.linkedProviders.filter(link => link.provider_code !== provider);
        this.success = 'Đã gỡ liên kết.';
        this.providerBusy = '';
      },
      error: err => {
        this.error = err?.error?.message ?? 'Không thể gỡ liên kết.';
        this.providerBusy = '';
      }
    });
  }

  requestPasswordSetup(): void {
    if (!this.passwordStatus || this.pwSaving) return;
    this.pwSaving = true;
    this.pwError = '';
    this.pwSuccess = '';
    this.auth.forgotPassword(this.passwordStatus.email).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: () => {
        this.pwSuccess = 'Hãy kiểm tra email để mở link đặt mật khẩu.';
        this.pwSaving = false;
      },
      error: err => {
        this.pwError = err?.error?.message ?? 'Không thể gửi link đặt mật khẩu.';
        this.pwSaving = false;
      }
    });
  }

  changePassword(): void {
    if (this.pwForm.invalid) return;
    const { currentPassword, newPassword, confirmPassword } = this.pwForm.value;
    if (newPassword !== confirmPassword) {
      this.pwError = 'Mật khẩu mới và mật khẩu xác nhận không khớp.';
      return;
    }
    this.pwSaving = true;
    this.pwError = '';
    this.pwSuccess = '';
    this.auth.changePassword(currentPassword, newPassword, confirmPassword).subscribe({
      next: () => {
        this.pwSuccess = 'Đã đổi mật khẩu.';
        this.pwForm.reset();
        this.pwSaving = false;
      },
      error: err => {
        const body = err?.error;
        if (body?.fieldErrors) {
          this.pwError = Object.values(body.fieldErrors).join(', ');
        } else {
          this.pwError = body?.message ?? `[${err.status}] Không thể đổi mật khẩu.`;
        }
        this.pwSaving = false;
      }
    });
  }
}
