import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { filter, finalize, switchMap } from 'rxjs';
import { AdminService } from '../../../../core/services/admin.service';
import { AdminAccount, AccountStatus } from '../../../../core/models/admin.model';
import { LoadingSpinnerComponent } from '../../../../shared/components/loading-spinner/loading-spinner.component';
import { ConfirmDialogComponent } from '../../../../shared/components/confirm-dialog/confirm-dialog.component';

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
  accounts: AdminAccount[] = [];
  loading = false;
  totalElements = 0;
  page = 0;
  size = 20;
  searchQuery = '';
  statusFilter: AccountStatus | '' = '';
  readonly updatingAccounts = new Set<number>();
  actionError = '';

  constructor(private adminService: AdminService, public router: Router, private dialog: MatDialog) {}

  ngOnInit(): void { this.load(); }

  load(): void {
    this.loading = true;
    this.adminService.listAccounts(this.page, this.size, this.statusFilter || undefined, this.searchQuery || undefined).subscribe({
      next: res => { this.accounts = res.content; this.totalElements = res.totalElements; this.loading = false; },
      error: () => this.loading = false
    });
  }

  onSearch(): void { this.page = 0; this.load(); }

  prevPage(): void { if (this.page > 0) { this.page--; this.load(); } }

  nextPage(): void {
    const maxPage = Math.ceil(this.totalElements / this.size) - 1;
    if (this.page < maxPage) { this.page++; this.load(); }
  }

  updateStatus(account: AdminAccount, status: AccountStatus): void {
    if (account.is_super_admin || this.updatingAccounts.has(account.id)) return;
    const action = status === 'LOCKED' ? 'Khoá' : account.status === 'LOCKED' ? 'Mở khoá' : 'Kích hoạt';
    const title = `${action} tài khoản`;
    const ref = this.dialog.open(ConfirmDialogComponent, {
      data: { title, message: `${title} “${account.username}”?`, confirmLabel: title }
    });
    ref.afterClosed().pipe(
      filter(confirmed => confirmed === true),
      switchMap(() => {
        this.actionError = '';
        this.updatingAccounts.add(account.id);
        return this.adminService.updateAccountStatus(account.id, status).pipe(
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
