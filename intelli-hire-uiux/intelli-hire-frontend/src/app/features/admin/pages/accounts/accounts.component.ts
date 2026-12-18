import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { filter, finalize, switchMap } from 'rxjs';
import { AdminService } from '../../../../core/services/admin.service';
import { AuthService } from '../../../../core/services/auth.service';
import { AdminAccount, AccountStatus } from '../../../../core/models/admin.model';
import { LoadingSpinnerComponent } from '../../../../shared/components/loading-spinner/loading-spinner.component';
import { ConfirmDialogComponent } from '../../../../shared/components/confirm-dialog/confirm-dialog.component';
import { AccountEditorComponent } from '../account-editor/account-editor.component';

import { ViLabelPipe } from '../../../../shared/pipes/vi-label.pipe';
@Component({
  selector: 'app-admin-accounts',
  standalone: true,
  imports: [ViLabelPipe, CommonModule, FormsModule, MatDialogModule, RouterLink, LoadingSpinnerComponent],
  templateUrl: './accounts.component.html',
  styleUrl: './accounts.component.scss'
})
export class AdminAccountsComponent implements OnInit {
  readonly Math = Math; // required for Math.ceil in template
  readonly statusActions = {
    ACTIVE: {
      label: 'Khóa',
      icon: 'lock',
      target: 'LOCKED',
      description: 'Tài khoản sẽ bị chặn đăng nhập cho đến khi được mở khóa.'
    },
    LOCKED: {
      label: 'Mở khóa',
      icon: 'lock_open',
      target: 'ACTIVE',
      description: 'Gỡ chặn đăng nhập do tài khoản bị khóa.'
    }
  } as const;
  accounts: AdminAccount[] = [];
  loading = false;
  totalElements = 0;
  page = 0;
  size = 20;
  searchQuery = '';
  statusFilter: AccountStatus | '' = '';
  readonly updatingAccounts = new Set<number>();
  actionError = '';

  constructor(
    private adminService: AdminService,
    public router: Router,
    private dialog: MatDialog,
    private auth: AuthService
  ) {}

  ngOnInit(): void { this.load(); }

  load(): void {
    this.loading = true;
    this.adminService.listAccounts(this.page, this.size, this.statusFilter || undefined, this.searchQuery || undefined).subscribe({
      next: res => { this.accounts = res.content; this.totalElements = res.totalElements; this.loading = false; },
      error: () => { this.loading = false; this.actionError = 'Không tải được danh sách tài khoản.'; }
    });
  }

  onSearch(): void { this.page = 0; this.load(); }

  prevPage(): void { if (this.page > 0) { this.page--; this.load(); } }

  nextPage(): void {
    const maxPage = Math.ceil(this.totalElements / this.size) - 1;
    if (this.page < maxPage) { this.page++; this.load(); }
  }

  get canCreate(): boolean {
    return this.auth.isSuperAdmin && this.auth.hasPermission('admin:accounts:create');
  }

  createAccount(): void {
    if (!this.canCreate) return;
    this.dialog.open(AccountEditorComponent, { data: null, width: '480px' }).afterClosed().subscribe(account => {
      if (account) void this.router.navigate(['/admin/accounts', account.id]);
    });
  }

  get canUpdateStatus(): boolean {
    return this.auth.hasPermission('admin:accounts:read')
      && ((this.auth.isSuperAdmin && this.auth.hasPermission('admin:accounts:update'))
        || this.auth.hasPermission('admin:accounts:lock'));
  }

  updateStatus(account: AdminAccount): void {
    if (!this.canUpdateStatus || this.updatingAccounts.has(account.id)) return;
    const action = this.statusActions[account.status];
    const title = `${action.label} tài khoản`;
    const ref = this.dialog.open(ConfirmDialogComponent, {
      autoFocus: '.btn-cancel',
      data: {
        title,
        message: `${title} “${account.username}”? ${action.description}`,
        confirmLabel: action.label
      }
    });
    ref.afterClosed().pipe(
      filter(confirmed => confirmed === true),
      switchMap(() => {
        this.actionError = '';
        this.updatingAccounts.add(account.id);
        return this.adminService.updateAccountStatus(account.id, action.target).pipe(
          finalize(() => this.updatingAccounts.delete(account.id))
        );
      })
    ).subscribe({
      next: () => this.load(),
      error: () => { this.actionError = 'Không cập nhật được trạng thái tài khoản. Hãy thử lại.'; }
    });
  }

  formatDate(d: string | null): string {
    if (!d) return '—';
    return new Date(d).toLocaleDateString('vi-VN', { year: 'numeric', month: 'short', day: 'numeric' });
  }
}
