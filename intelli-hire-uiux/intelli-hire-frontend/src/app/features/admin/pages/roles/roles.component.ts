import { Component, OnInit, inject } from '@angular/core';
import { FormsModule, NgForm } from '@angular/forms';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { filter, finalize, switchMap } from 'rxjs';
import { AdminPermission, AdminRole, PageResponse, RolePermissionChoice } from '../../../../core/models/admin.model';
import { AdminService } from '../../../../core/services/admin.service';
import { AuthService } from '../../../../core/services/auth.service';
import { ConfirmDialogComponent } from '../../../../shared/components/confirm-dialog/confirm-dialog.component';
import { RolePermissionsDialogComponent } from './role-permissions-dialog.component';
import { RolePermissionOptionsComponent } from './role-permission-options.component';

@Component({
  standalone: true,
  imports: [FormsModule, MatDialogModule, RolePermissionOptionsComponent],
  templateUrl: './roles.component.html',
  styleUrl: '../../styles/admin-workspace.scss'
})
export class RolesComponent implements OnInit {
  private readonly admin = inject(AdminService);
  private readonly dialog = inject(MatDialog);
  readonly auth = inject(AuthService);

  roles: PageResponse<AdminRole> | null = null;
  permissions: PageResponse<AdminPermission> | null = null;
  creating = false;
  editing: AdminRole | null = null;
  name = '';
  description = '';
  active = true;
  saving = false;
  loadingRoles = false;
  loadingPermissions = false;
  roleError = '';
  permissionError = '';
  permissionSuccess = '';
  creationPermissions: RolePermissionChoice[] | null = null;
  creationPermissionIds: ReadonlySet<number> = new Set();
  loadingCreationPermissions = false;
  creationPermissionError = '';

  ngOnInit(): void {
    this.loadRoles();
    if (this.auth.hasPermission('admin:permissions:read')) this.loadPermissions();
  }

  loadRoles(page = 0): void {
    this.loadingRoles = true;
    this.roleError = '';
    this.admin.listRoles(page, 20).pipe(finalize(() => { this.loadingRoles = false; })).subscribe({
      next: result => { this.roles = result; },
      error: () => { this.roleError = 'Không tải được danh sách vai trò.'; }
    });
  }

  loadPermissions(page = 0): void {
    this.loadingPermissions = true;
    this.permissionError = '';
    this.admin.listPermissions(page).pipe(finalize(() => { this.loadingPermissions = false; })).subscribe({
      next: result => { this.permissions = result; },
      error: () => { this.permissionError = 'Không tải được danh mục quyền.'; }
    });
  }

  openEditor(role: AdminRole | null = null): void {
    this.editing = role;
    this.creating = !role;
    this.name = role?.name ?? '';
    this.description = role?.description ?? '';
    this.active = role?.is_active ?? true;
    this.roleError = '';
    if (this.creating) {
      this.creationPermissionIds = new Set();
      this.loadCreationPermissions();
    }
  }

  loadCreationPermissions(): void {
    if (this.loadingCreationPermissions) return;
    this.creationPermissions = null;
    this.creationPermissionError = '';
    this.loadingCreationPermissions = true;
    this.admin.getCreateRolePermissions().pipe(finalize(() => { this.loadingCreationPermissions = false; })).subscribe({
      next: permissions => { this.creationPermissions = permissions; },
      error: () => { this.creationPermissionError = 'Không tải được danh sách quyền có thể gán.'; }
    });
  }

  openPermissions(role: AdminRole): void {
    this.permissionSuccess = '';
    this.dialog.open(RolePermissionsDialogComponent, { data: role, width: '640px' }).afterClosed().subscribe(saved => {
      if (saved) this.permissionSuccess = `Đã lưu quyền của ${role.name}.`;
    });
  }

  closeEditor(): void {
    this.editing = null;
    this.creating = false;
  }

  save(form: NgForm): void {
    if (this.saving || (!this.editing && !this.creating) || (this.creating && !this.creationPermissions)) return;
    const name = this.name.trim();
    if (!name || form.invalid) {
      this.roleError = 'Hãy nhập tên vai trò từ 1 đến 50 ký tự.';
      return;
    }
    this.saving = true;
    this.roleError = '';
    const request = this.editing
      ? this.admin.updateRole(this.editing.id, name, this.description.trim(), this.active)
      : this.admin.createRole(name, this.description.trim(), [...this.creationPermissionIds]);
    request.pipe(finalize(() => { this.saving = false; })).subscribe({
      next: () => {
        const page = this.editing ? this.roles?.number : 0;
        this.closeEditor();
        this.loadRoles(page);
      },
      error: response => { this.roleError = response.error?.message ?? 'Không thể lưu vai trò.'; }
    });
  }

  delete(role: AdminRole): void {
    if (this.saving || role.is_system) return;
    this.dialog.open(ConfirmDialogComponent, {
      autoFocus: '.btn-cancel',
      data: {
        title: 'Xóa vai trò',
        message: `Xóa vai trò “${role.name}” và gỡ vai trò này khỏi các tài khoản đang được gán?`,
        confirmLabel: 'Xóa vai trò'
      }
    }).afterClosed().pipe(
      filter(confirmed => confirmed === true),
      switchMap(() => {
        this.saving = true;
        return this.admin.deleteRole(role.id).pipe(finalize(() => { this.saving = false; }));
      })
    ).subscribe({
      next: () => {
        const page = this.roles?.number ?? 0;
        this.closeEditor();
        this.loadRoles(this.roles?.content.length === 1 ? Math.max(0, page - 1) : page);
      },
      error: response => { this.roleError = response.error?.message ?? 'Không thể xóa vai trò.'; }
    });
  }
}
