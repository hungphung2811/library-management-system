-- File của tenant (context file). Metadata ở stored_files; nội dung ở Cloudflare R2 hoặc, khi chưa có R2, ở
-- stored_file_contents (cột storage của từng file cho biết nơi lưu).
CREATE TABLE stored_files (
    id            UUID         PRIMARY KEY,
    tenant_id     UUID         NOT NULL,
    object_key    VARCHAR(300) NOT NULL,
    original_name VARCHAR(255) NOT NULL,
    content_type  VARCHAR(100) NOT NULL,
    size_bytes    BIGINT       NOT NULL,
    storage       VARCHAR(20)  NOT NULL,
    created_by    UUID         NULL,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_stored_files_object_key UNIQUE (object_key),
    CONSTRAINT ck_stored_files_size CHECK (size_bytes > 0),
    CONSTRAINT ck_stored_files_storage CHECK (storage IN ('R2', 'DATABASE'))
);
CREATE INDEX idx_stored_files_tenant_created ON stored_files (tenant_id, created_at DESC, id DESC);

-- Nội dung file lưu trong DB (dự phòng khi chưa có R2). Ghi trước metadata nên không có khóa ngoại tới stored_files.
CREATE TABLE stored_file_contents (
    object_key   VARCHAR(300) PRIMARY KEY,
    tenant_id    UUID         NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    content      BYTEA        NOT NULL
);
-- Ảnh/PDF đã nén sẵn: bỏ bước thử nén TOAST
ALTER TABLE stored_file_contents ALTER COLUMN content SET STORAGE EXTERNAL;

-- ===== Row-Level Security (fail-closed), cùng mẫu bảng menus =====
ALTER TABLE stored_files ENABLE ROW LEVEL SECURITY;
ALTER TABLE stored_files FORCE ROW LEVEL SECURITY;
CREATE POLICY tenant_isolation ON stored_files
    USING (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid);

ALTER TABLE stored_file_contents ENABLE ROW LEVEL SECURITY;
ALTER TABLE stored_file_contents FORCE ROW LEVEL SECURITY;
CREATE POLICY tenant_isolation ON stored_file_contents
    USING (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid);
