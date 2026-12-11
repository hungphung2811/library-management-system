-- Bỏ tính năng chốt ca thu ngân (ADR-0030 gói B). Xóa cột shift_id trên các bảng tiền (khóa ngoại và index của cột
-- đi theo), rồi xóa 3 bảng ca. Dữ liệu ca hiện có bị xóa luôn. Không sửa V17 đã chạy.
ALTER TABLE payment_intents DROP COLUMN IF EXISTS shift_id;
ALTER TABLE payment_records DROP COLUMN IF EXISTS shift_id;
ALTER TABLE refunds         DROP COLUMN IF EXISTS shift_id;

DROP TABLE IF EXISTS cashier_shift_events;
DROP TABLE IF EXISTS cashier_shifts;
DROP TABLE IF EXISTS cashier_shift_settings;
