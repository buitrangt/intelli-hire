import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from './api.service';
import { AccountIdentity, AdminAccount, AccountRole, AdminRole, AdminPermission, AccountStatus, CreateAdminAccount, PageResponse, RolePermissionChoice, RolePermissionSelection } from '../models/admin.model';

@Injectable({ providedIn: 'root' })
export class AdminService {
  constructor(private api: ApiService) {}

  listAccounts(page = 0, size = 20, status?: AccountStatus, search?: string): Observable<PageResponse<AdminAccount>> {
    const params: Record<string, string> = { page: String(page), size: String(size) };
    if (status) params['status'] = status;
    if (search) params['search'] = search;
    return this.api.get<PageResponse<AdminAccount>>('/v1/admin/accounts', params);
  }

  getAccount(id: number): Observable<AdminAccount> {
    return this.api.get<AdminAccount>(`/v1/admin/accounts/${id}`);
  }

  getAccountUsernames(ids: readonly number[]): Observable<Record<number, string>> {
    return this.api.get<Record<number, string>>('/v1/admin/accounts/usernames', { ids });
  }

  createAccount(account: CreateAdminAccount): Observable<AdminAccount> {
    return this.api.post<AdminAccount>('/v1/admin/accounts', account);
  }

  updateAccount(id: number, account: AccountIdentity): Observable<AdminAccount> {
    return this.api.put<AdminAccount>(`/v1/admin/accounts/${id}`, account);
  }

  deleteAccount(id: number): Observable<void> {
    return this.api.delete<void>(`/v1/admin/accounts/${id}`);
  }

  updateAccountStatus(id: number, status: AccountStatus, reason?: string): Observable<AdminAccount> {
    return this.api.patch<AdminAccount>(`/v1/admin/accounts/${id}/status`, { status, reason });
  }

  getAccountRoles(id: number): Observable<AccountRole[]> {
    return this.api.get<AccountRole[]>(`/v1/admin/accounts/${id}/roles`);
  }

  assignRole(accountId: number, roleId: number): Observable<void> {
    return this.api.post<void>(`/v1/admin/accounts/${accountId}/roles`, { role_id: roleId });
  }

  removeRole(accountId: number, roleId: number): Observable<void> {
    return this.api.delete<void>(`/v1/admin/accounts/${accountId}/roles/${roleId}`);
  }

  listRoles(page = 0, size = 50): Observable<PageResponse<AdminRole>> {
    return this.api.get<PageResponse<AdminRole>>('/v1/admin/roles', { page: String(page), size: String(size) });
  }

  createRole(name: string, description: string, permissionIds: readonly number[]): Observable<AdminRole> {
    return this.api.post<AdminRole>('/v1/admin/roles', { name, description, permission_ids: permissionIds });
  }

  getCreateRolePermissions(): Observable<RolePermissionChoice[]> {
    return this.api.get<RolePermissionChoice[]>('/v1/admin/roles/permissions');
  }

  updateRole(id: number, name: string, description: string, isActive: boolean): Observable<AdminRole> {
    return this.api.put<AdminRole>(`/v1/admin/roles/${id}`, { name, description, is_active: isActive });
  }

  deleteRole(id: number): Observable<void> {
    return this.api.delete<void>(`/v1/admin/roles/${id}`);
  }

  listPermissions(page = 0): Observable<PageResponse<AdminPermission>> {
    return this.api.get<PageResponse<AdminPermission>>('/v1/admin/permissions', { page, size: 20 });
  }

  getRolePermissions(roleId: number): Observable<RolePermissionSelection> {
    return this.api.get<RolePermissionSelection>(`/v1/admin/roles/${roleId}/permissions`);
  }

  updateRolePermissions(roleId: number, permissionIds: number[]): Observable<void> {
    return this.api.put<void>(`/v1/admin/roles/${roleId}/permissions`, { permission_ids: permissionIds });
  }
}
