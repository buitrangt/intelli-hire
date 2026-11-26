import { Component, inject } from '@angular/core';
import { FormsModule, NgForm } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { finalize } from 'rxjs';
import { AdminAccount } from '../../../../core/models/admin.model';
import { AdminService } from '../../../../core/services/admin.service';

@Component({
  standalone: true,
  imports: [FormsModule, MatDialogModule],
  templateUrl: './account-editor.component.html',
  styleUrl: '../../styles/admin-workspace.scss'
})
export class AccountEditorComponent {
  readonly account = inject<AdminAccount | null>(MAT_DIALOG_DATA);
  private readonly dialog = inject(MatDialogRef<AccountEditorComponent, AdminAccount>);
  private readonly admin = inject(AdminService);

  username = this.account?.username ?? '';
  email = this.account?.email ?? '';
  password = '';
  confirmation = '';
  saving = false;
  error = '';

  save(form: NgForm): void {
    if (this.saving) return;
    const identity = { email: this.email.trim(), username: this.username.trim() };
    if (form.invalid || identity.username.length < 3) {
      this.error = 'Hãy kiểm tra email, tên đăng nhập và các trường bắt buộc.';
      return;
    }
    if (!this.account && (this.password !== this.confirmation || new TextEncoder().encode(this.password).length > 72)) {
      this.error = 'Mật khẩu xác nhận phải khớp và mật khẩu phải nằm trong giới hạn 72 byte UTF-8.';
      return;
    }

    this.error = '';
    this.saving = this.dialog.disableClose = true;
    const request = this.account
      ? this.admin.updateAccount(this.account.id, identity)
      : this.admin.createAccount({ ...identity, password: this.password, confirmPassword: this.confirmation });
    request.pipe(finalize(() => { this.saving = this.dialog.disableClose = false; })).subscribe({
      next: account => this.dialog.close(account),
      error: response => { this.error = response.error?.message ?? 'Không thể lưu tài khoản.'; }
    });
  }
}
