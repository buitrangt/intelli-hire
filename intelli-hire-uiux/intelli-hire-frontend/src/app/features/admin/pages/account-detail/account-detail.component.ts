import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { filter, finalize, switchMap } from 'rxjs';
import { AdminService } from '../../../../core/services/admin.service';
import { AuthService } from '../../../../core/services/auth.service';
import { AdminAccount, AccountRole, AdminRole } from '../../../../core/models/admin.model';
import { LoadingSpinnerComponent } from '../../../../shared/components/loading-spinner/loading-spinner.component';
import { ConfirmDialogComponent } from '../../../../shared/components/confirm-dialog/confirm-dialog.component';
import { AccountEditorComponent } from '../account-editor/account-editor.component';

import { ViLabelPipe } from '../../../../shared/pipes/vi-label.pipe';
@Component({
  selector: 'app-account-detail',
  standalone: true,
  imports: [ViLabelPipe, CommonModule, RouterLink, LoadingSpinnerComponent, MatDialogModule],
  templateUrl: './account-detail.component.html',
  styleUrl: './account-detail.component.scss'
})
export class AccountDetailComponent implements OnInit {
  account: AdminAccount | null = null;
  roles: AccountRole[] = [];
  allRoles: AdminRole[] = [];
  loading = false;
  deleting = false;
  rolesLoaded = false;
  error = '';
  success = '';

  constructor(
    private route: ActivatedRoute,
    private adminService: AdminService,
    private auth: AuthService,
    private dialog: MatDialog,
    private router: Router
  ) {}

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    this.loading = true;
    this.adminService.getAccount(id).subscribe({
      next: account => { this.account = account; this.loading = false; },
      error: () => { this.error = 'Không thể xem tài khoản này.'; this.loading = false; }
    });
    this.adminService.getAccountRoles(id).subscribe({
      next: roles => { this.roles = roles; this.rolesLoaded = true; },
      error: () => { this.error = 'Không tải được vai trò của tài khoản.'; }
    });
    if (this.canManageRoles && this.auth.hasPermission('admin:roles:read')) {
      this.adminService.listRoles().subscribe({ next: r => this.allRoles = r.content, error: () => {} });
    }
  }

  get canManageRoles(): boolean {
    return this.auth.isSuperAdmin && this.auth.hasPermission('admin:roles:assign');
  }

  get canEdit(): boolean {
    return this.auth.isSuperAdmin && this.auth.hasPermission('admin:accounts:update');
  }

  get canDelete(): boolean {
    return !!this.account && this.rolesLoaded && this.account.id !== this.auth.currentUser?.accountId
      && !this.roles.some(role => role.role_name === 'SUPER_ADMIN' && (!role.expires_at || Date.parse(role.expires_at) > Date.now()))
      && this.auth.isSuperAdmin && this.auth.hasPermission('admin:accounts:delete');
  }

  canRemoveRole(role: AccountRole): boolean {
    return this.canManageRoles
      && !(this.account?.id === this.auth.currentUser?.accountId && role.role_name === 'SUPER_ADMIN');
  }

  editAccount(): void {
    if (!this.canEdit || !this.account) return;
    this.dialog.open(AccountEditorComponent, { data: this.account, width: '480px' }).afterClosed().subscribe(account => {
      if (account) {
        this.account = account;
        this.error = '';
        this.success = 'Đã cập nhật tài khoản.';
      }
    });
  }

  deleteAccount(): void {
    const account = this.account;
    if (!account || !this.canDelete || this.deleting) return;
    this.dialog.open(ConfirmDialogComponent, {
      autoFocus: '.btn-cancel',
      data: {
        title: 'Xóa tài khoản',
        message: `Xóa vĩnh viễn tài khoản “${account.username}”? Các báo cáo và dữ liệu luyện tập đã tạo vẫn được lưu.`,
        confirmLabel: 'Xóa tài khoản'
      }
    }).afterClosed().pipe(
      filter(confirmed => confirmed === true),
      switchMap(() => {
        this.deleting = true;
        this.error = '';
        return this.adminService.deleteAccount(account.id).pipe(finalize(() => { this.deleting = false; }));
      })
    ).subscribe({
      next: () => { void this.router.navigate(['/admin/accounts']); },
      error: response => { this.error = response.error?.message ?? 'Không thể xóa tài khoản.'; }
    });
  }

  get unassignedRoles(): AdminRole[] {
    const assignedIds = new Set(this.roles.map(r => r.role_id));
    return this.allRoles.filter(r => !assignedIds.has(r.id));
  }

  assignRole(roleId: number): void {
    if (!this.account || !this.canManageRoles) return;
    this.adminService.assignRole(this.account.id, roleId).pipe(
      switchMap(() => this.adminService.getAccountRoles(this.account!.id))
    ).subscribe({
      next: r => { this.roles = r; this.success = 'Đã gán vai trò.'; },
      error: err => { this.error = err?.error?.message ?? 'Không thể gán vai trò'; }
    });
  }

  removeRole(roleId: number): void {
    const role = this.roles.find(assignment => assignment.role_id === roleId);
    if (!this.account || !role || !this.canRemoveRole(role)) return;
    this.adminService.removeRole(this.account.id, roleId).subscribe({
      next: () => { this.roles = this.roles.filter(r => r.role_id !== roleId); this.success = 'Đã gỡ vai trò.'; },
      error: err => { this.error = err?.error?.message ?? 'Không thể gỡ vai trò'; }
    });
  }
}
