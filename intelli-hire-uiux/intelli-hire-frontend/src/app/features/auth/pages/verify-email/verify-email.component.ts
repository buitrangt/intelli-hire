import { Component, DestroyRef, OnInit, inject } from '@angular/core';
import { CommonModule, Location } from '@angular/common';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { finalize, interval, map, startWith, takeWhile } from 'rxjs';
import { AuthService } from '../../../../core/services/auth.service';

const RESEND_COOLDOWN_MS = 60_000;

@Component({
  selector: 'app-verify-email',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink],
  templateUrl: './verify-email.component.html',
  styleUrl: './verify-email.component.scss'
})
export class VerifyEmailComponent implements OnInit {
  status: 'loading' | 'success' | 'error' | 'request' = 'loading';
  message = '';
  resendMessage = '';
  registrationEmail = '';
  readonly email = new FormControl('', {
    nonNullable: true,
    validators: [Validators.required, Validators.email, Validators.maxLength(100)]
  });
  readonly form = new FormGroup({ email: this.email });
  sending = false;
  resendSeconds = 0;
  private readonly destroyRef = inject(DestroyRef);

  constructor(private route: ActivatedRoute, private auth: AuthService, private location: Location) {}

  ngOnInit(): void {
    const state = this.location.getState() as { verificationEmail?: string; verificationSentAt?: number } | null;
    if (state?.verificationSentAt) this.startCooldown(state.verificationSentAt);

    const token = this.route.snapshot.queryParamMap.get('token');
    if (!token) {
      this.status = 'request';
      if (state?.verificationEmail) {
        this.registrationEmail = state.verificationEmail;
        this.email.setValue(this.registrationEmail);
        this.resendMessage = 'Đăng ký thành công. Vui lòng kiểm tra hộp thư để xác minh tài khoản.';
      }
      return;
    }
    this.auth.verifyEmail(token).subscribe({
      next: () => { this.status = 'success'; this.message = 'Xác minh email thành công! Bạn có thể đăng nhập.'; },
      error: err => { this.status = 'error'; this.message = err?.error?.message ?? 'Xác minh thất bại. Liên kết có thể đã hết hạn.'; }
    });
  }

  resend(): void {
    this.email.markAsTouched();
    if (this.email.invalid || this.sending || this.resendSeconds > 0) return;

    this.sending = true;
    this.resendMessage = '';
    this.auth.resendVerification(this.email.value).pipe(
      takeUntilDestroyed(this.destroyRef),
      finalize(() => { this.sending = false; })
    ).subscribe({
      next: () => {
        this.status = 'request';
        this.resendMessage = 'Nếu tài khoản cần xác thực, bạn sẽ nhận được liên kết qua email.';
        const sentAt = Date.now();
        this.location.replaceState(this.location.path(true), '', {
          ...(this.location.getState() as object), verificationSentAt: sentAt
        });
        this.startCooldown(sentAt);
      },
      error: err => {
        this.status = 'error';
        this.message = err?.error?.message ?? 'Không thể gửi yêu cầu. Vui lòng thử lại.';
      }
    });
  }

  private startCooldown(sentAt: number): void {
    const availableAt = sentAt + RESEND_COOLDOWN_MS;
    interval(1000).pipe(
      startWith(0),
      map(() => Math.max(0, Math.ceil((availableAt - Date.now()) / 1000))),
      takeWhile(seconds => seconds > 0, true),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe(seconds => { this.resendSeconds = seconds; });
  }
}
