import { Component, OnInit, inject } from '@angular/core';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { finalize } from 'rxjs';
import { AdminRole, RolePermissionSelection } from '../../../../core/models/admin.model';
import { AdminService } from '../../../../core/services/admin.service';
import { AuthService } from '../../../../core/services/auth.service';

import { RolePermissionOptionsComponent } from './role-permission-options.component';

@Component({
  standalone: true,
  imports: [MatDialogModule, RolePermissionOptionsComponent],
  templateUrl: './role-permissions-dialog.component.html'
})
export class RolePermissionsDialogComponent implements OnInit {
  readonly role = inject<AdminRole>(MAT_DIALOG_DATA);
  private readonly admin = inject(AdminService);
  private readonly auth = inject(AuthService);
  private readonly dialog = inject(MatDialogRef<RolePermissionsDialogComponent, boolean>);
  selectedIds: ReadonlySet<number> = new Set();

  selection: RolePermissionSelection | null = null;
  loading = false;
  saving = false;
  error = '';

  get editable(): boolean {
    return this.selection?.editable === true && this.auth.hasPermission('admin:roles:update');
  }

  get changed(): boolean {
    return this.selection?.permissions.some(permission =>
      permission.assignable && permission.selected !== this.selectedIds.has(permission.id)
    ) ?? false;
  }

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading = true;
    this.error = '';
    this.admin.getRolePermissions(this.role.id).pipe(finalize(() => { this.loading = false; })).subscribe({
      next: selection => {
        this.selection = selection;
        this.selectedIds = new Set(selection.permissions.filter(permission => permission.selected && permission.assignable)
          .map(permission => permission.id));
      },
      error: () => { this.error = 'Không tải được quyền của vai trò.'; }
    });
  }

  save(): void {
    if (!this.editable || !this.changed || this.saving) return;
    this.error = '';
    this.saving = this.dialog.disableClose = true;
    this.admin.updateRolePermissions(this.role.id, [...this.selectedIds])
      .pipe(finalize(() => { this.saving = this.dialog.disableClose = false; }))
      .subscribe({
        next: () => this.dialog.close(true),
        error: response => { this.error = response.error?.message ?? 'Không lưu được quyền của vai trò.'; }
      });
  }
}
