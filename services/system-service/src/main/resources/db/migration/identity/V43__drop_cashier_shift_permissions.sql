-- Bỏ tính năng chốt ca thu ngân: gỡ 12 khóa CashierShift* do V40 đăng ký, kể cả quyền đã gán cho role của từng tenant.
-- role_permissions bật FORCE RLS (lọc theo roles của app.tenant_id), nên xóa lần lượt trong phạm vi từng tenant;
-- bảng tenants, permissions, role_template_permissions là bảng toàn cục.
DO $$
DECLARE
    t uuid;
BEGIN
    FOR t IN SELECT id FROM tenants LOOP
        PERFORM set_config('app.tenant_id', t::text, true);
        DELETE FROM role_permissions WHERE permission_code LIKE 'CashierShift%Controller/%';
    END LOOP;
    PERFORM set_config('app.tenant_id', '', true);
END
$$;

DELETE FROM role_template_permissions WHERE permission_code LIKE 'CashierShift%Controller/%';
DELETE FROM permissions WHERE code LIKE 'CashierShift%Controller/%';
