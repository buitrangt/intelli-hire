import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { AuthService } from '../../../../core/services/auth.service';

@Component({
  selector: 'app-oauth-callback',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './oauth-callback.component.html',
  styleUrl: './oauth-callback.component.scss'
})
export class OAuthCallbackComponent implements OnInit {
  error = '';

  constructor(private route: ActivatedRoute, private router: Router, private auth: AuthService) {}

  ngOnInit(): void {
    const code = this.route.snapshot.queryParamMap.get('code');
    const state = this.route.snapshot.queryParamMap.get('state');
    const provider = this.route.snapshot.paramMap.get('provider');

    const transaction = this.auth.takeOAuthTransaction(provider, state);
    if (!transaction) {
      this.error = 'Phiên xác thực không còn hợp lệ. Vui lòng bắt đầu lại.';
      return;
    }

    const linking = transaction.mode === 'link';
    if (!code) {
      const message = 'Bạn đã hủy xác thực hoặc nhà cung cấp từ chối yêu cầu.';
      if (linking) this.auth.finishOAuthLink(message, false);
      else this.error = message;
      return;
    }

    this.auth.handleOAuthCallback(transaction, code).subscribe({
      next: () => {
        if (linking) this.auth.finishOAuthLink('Đã liên kết phương thức đăng nhập.', true);
        else void this.router.navigate(['/resumes'], { replaceUrl: true });
      },
      error: err => {
        const message = err?.error?.message ?? 'Xác thực OAuth thất bại.';
        if (linking) this.auth.finishOAuthLink(message, false);
        else this.error = message;
      }
    });
  }
}
