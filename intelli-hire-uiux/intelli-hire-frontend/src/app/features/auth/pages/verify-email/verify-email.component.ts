import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { finalize } from 'rxjs';
import { AuthService } from '../../../../core/services/auth.service';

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
  readonly email = new FormControl('', {
    nonNullable: true,
    validators: [Validators.required, Validators.email, Validators.maxLength(100)]
  });
  sending = false;

  constructor(private route: ActivatedRoute, private auth: AuthService) {}

  ngOnInit(): void {
    const token = this.route.snapshot.queryParamMap.get('token');
    if (!token) { this.status = 'request'; return; }
    this.auth.verifyEmail(token).subscribe({
      next: () => { this.status = 'success'; this.message = 'Xác minh email thành công! Bạn có thể đăng nhập.'; },
      error: err => { this.status = 'error'; this.message = err?.error?.message ?? 'Xác minh thất bại. Liên kết có thể đã hết hạn.'; }
    });
  }

  resend(): void {
    this.email.markAsTouched();
    if (this.email.invalid || this.sending) return;

    this.sending = true;
    this.auth.resendVerification(this.email.value).pipe(
      finalize(() => { this.sending = false; })
    ).subscribe({
      next: () => {
        this.status = 'success';
        this.message = 'Nếu tài khoản cần xác thực, bạn sẽ nhận được liên kết qua email.';
      },
      error: err => {
        this.status = 'error';
        this.message = err?.error?.message ?? 'Không thể gửi yêu cầu. Vui lòng thử lại.';
      }
    });
  }
}
