import { Component, computed, input, output } from '@angular/core';
import { RolePermissionChoice } from '../../../../core/models/admin.model';

const CATEGORY_LABELS: Record<string, string> = {
  self: 'Tài khoản và hồ sơ cá nhân',
  'admin:accounts': 'Quản trị tài khoản',
  'admin:roles': 'Quản trị vai trò',
  'admin:permissions': 'Danh mục quyền'
};

@Component({
  selector: 'app-role-permission-options',
  standalone: true,
  templateUrl: './role-permission-options.component.html',
  styleUrl: './role-permission-options.component.scss'
})
export class RolePermissionOptionsComponent {
  readonly permissions = input.required<RolePermissionChoice[]>();
  readonly selectedIds = input.required<ReadonlySet<number>>();
  readonly disabled = input(false);
  readonly selectionChange = output<ReadonlySet<number>>();
  readonly assignableIds = computed(() => this.permissions()
    .filter(permission => permission.assignable)
    .map(permission => permission.id));

  readonly groups = computed(() => {
    const groups = new Map<string, RolePermissionChoice[]>();
    for (const permission of this.permissions()) {
      const group = groups.get(permission.category) ?? [];
      group.push(permission);
      groups.set(permission.category, group);
    }
    return [...groups].map(([category, permissions]) => ({
      category, label: CATEGORY_LABELS[category] ?? category, permissions
    }));
  });

  isSelected(permission: RolePermissionChoice): boolean {
    return permission.assignable ? this.selectedIds().has(permission.id) : permission.selected;
  }

  setSelected(permission: RolePermissionChoice, checked: boolean): void {
    if (this.disabled() || !permission.assignable) return;
    const ids = new Set(this.selectedIds());
    if (checked) ids.add(permission.id);
    else ids.delete(permission.id);
    this.selectionChange.emit(ids);
  }

  setAllSelected(checked: boolean): void {
    if (!this.disabled()) this.selectionChange.emit(new Set(checked ? this.assignableIds() : []));
  }
}
