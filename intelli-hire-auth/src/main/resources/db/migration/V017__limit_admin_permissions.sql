DELETE FROM role_permissions rp
USING roles r, permissions p
WHERE rp.role_id = r.id AND rp.permission_id = p.id
  AND r.name IN ('ADMIN', 'ROLE_ADMIN')
  AND (p.code LIKE 'admin:accounts:%' OR p.code LIKE 'admin:roles:%'
       OR p.code LIKE 'admin:permissions:%')
  AND p.code NOT IN ('admin:accounts:read', 'admin:accounts:lock');
