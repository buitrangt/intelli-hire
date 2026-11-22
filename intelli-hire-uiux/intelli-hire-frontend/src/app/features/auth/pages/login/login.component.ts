import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../../../core/services/auth.service';
import { OAuthProvider } from '../../../../core/models/auth.model';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink],
  templateUrl: './login.component.html',
  styleUrl: './login.component.scss'
})
export class LoginComponent implements OnInit {
  form: FormGroup;
  loading = false;
  error = '';
  showPassword = false;
  oauthProviders: OAuthProvider[] = [];

  constructor(private fb: FormBuilder, private auth: AuthService, private router: Router) {
    this.form = this.fb.group({
      identifier: ['', Validators.required],
      password: ['', Validators.required],
      remember: [true]
    });
  }

  ngOnInit(): void {
    if (this.auth.isLoggedIn) { this.router.navigate([this.homeRoute]); return; }
    this.auth.getOAuthProviders().subscribe({ next: p => this.oauthProviders = p, error: () => {} });
  }

  submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.loading = true; this.error = '';
    const { identifier, password, remember } = this.form.value;
    this.auth.login({ identifier, password }, !!remember).subscribe({
      next: () => { this.loading = false; this.router.navigate([this.homeRoute]); },
      error: err => { this.error = err?.error?.message ?? 'Thông tin đăng nhập không đúng'; this.loading = false; }
    });
  }

  private get homeRoute(): string {
    return this.auth.isAdmin ? '/admin/accounts' : '/home';
  }

  loginWithOAuth(provider: string): void {
    this.auth.getOAuthAuthorizationUrl(provider).subscribe({
      next: res => { localStorage.setItem('oauth_state', res.state); window.location.href = res.authorization_url; },
      error: () => { this.error = 'Không thể bắt đầu đăng nhập OAuth'; }
    });
  }
}
