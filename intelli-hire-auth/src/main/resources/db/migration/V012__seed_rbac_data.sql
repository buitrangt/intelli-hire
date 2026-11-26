-- V012: Seed RBAC data (roles, permissions, role-permission assignments)

-- =============================================================================
-- 1. Insert system roles
-- =============================================================================
INSERT INTO roles (name, is_system, is_active) VALUES
    ('USER',        true, true),
    ('ADMIN',       true, true),
    ('SUPER_ADMIN', true, true);

-- =============================================================================
-- 2. Insert permissions
-- =============================================================================

-- Category: self (user's own resources)
INSERT INTO permissions (code, name, category) VALUES
    ('accounts:read:self',   'Xem tài khoản của mình',       'self'),
    ('accounts:update:self', 'Cập nhật tài khoản của mình',  'self'),
    ('profiles:read:self',   'Xem hồ sơ của mình',           'self'),
    ('profiles:update:self', 'Cập nhật hồ sơ của mình',      'self');

-- Category: admin:accounts
INSERT INTO permissions (code, name, category) VALUES
    ('admin:accounts:read',   'Xem tài khoản',              'admin:accounts'),
    ('admin:accounts:create', 'Tạo tài khoản',              'admin:accounts'),
    ('admin:accounts:update', 'Cập nhật tài khoản',          'admin:accounts'),
    ('admin:accounts:delete', 'Xóa tài khoản',               'admin:accounts'),
    ('admin:accounts:lock',   'Khóa và mở khóa tài khoản',   'admin:accounts');

-- Category: admin:roles
INSERT INTO permissions (code, name, category) VALUES
    ('admin:roles:read',   'Xem vai trò',          'admin:roles'),
    ('admin:roles:create', 'Tạo vai trò',          'admin:roles'),
    ('admin:roles:update', 'Cập nhật vai trò',      'admin:roles'),
    ('admin:roles:delete', 'Xóa vai trò',           'admin:roles'),
    ('admin:roles:assign', 'Gán và gỡ vai trò',     'admin:roles');

-- Category: admin:permissions
INSERT INTO permissions (code, name, category) VALUES
    ('admin:permissions:read', 'Xem danh mục quyền', 'admin:permissions');

-- =============================================================================
-- 3. Assign permissions to roles
-- =============================================================================

-- USER role → 4 'self' permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r, permissions p
WHERE r.name = 'USER'
  AND p.code IN (
      'accounts:read:self',
      'accounts:update:self',
      'profiles:read:self',
      'profiles:update:self'
  );

-- ADMIN role → all 15 permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r, permissions p
WHERE r.name = 'ADMIN';

-- SUPER_ADMIN role → all 15 permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r, permissions p
WHERE r.name = 'SUPER_ADMIN';
