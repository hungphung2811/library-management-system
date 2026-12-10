package lms.system.file.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.time.Instant;
import java.util.UUID;
import lms.system.file.domain.StorageBackend;
import lms.system.file.domain.StoredFile;
import org.hibernate.annotations.TenantId;
import org.springframework.data.domain.Persistable;

/** Metadata file của một tenant (system V7). Bản ghi chỉ thêm và xóa, không sửa. */
@Entity
@Table(name = "stored_files")
class StoredFileJpaEntity implements Persistable<UUID> {

    @Id
    private UUID id;

    @TenantId
    @Column(name = "tenant_id", nullable = false, updatable = false)
    private UUID tenantId;

    @Column(name = "object_key", nullable = false, updatable = false, length = 300)
    private String objectKey;

    @Column(name = "original_name", nullable = false, updatable = false, length = 255)
    private String originalName;

    @Column(name = "content_type", nullable = false, updatable = false, length = 100)
    private String contentType;

    @Column(name = "size_bytes", nullable = false, updatable = false)
    private long sizeBytes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 20)
    private StorageBackend storage;

    @Column(name = "created_by", updatable = false)
    private UUID createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Transient
    private boolean persisted;

    protected StoredFileJpaEntity() {
    }

    static StoredFileJpaEntity from(StoredFile file) {
        StoredFileJpaEntity e = new StoredFileJpaEntity();
        e.id = file.id();
        e.tenantId = file.tenantId();
        e.objectKey = file.objectKey();
        e.originalName = file.originalName();
        e.contentType = file.contentType();
        e.sizeBytes = file.sizeBytes();
        e.storage = file.storage();
        e.createdBy = file.createdBy();
        e.createdAt = file.createdAt();
        return e;
    }

    StoredFile toDomain() {
        return new StoredFile(id, tenantId, objectKey, originalName, contentType, sizeBytes, storage, createdBy,
                createdAt);
    }

    @Override
    public UUID getId() {
        return id;
    }

    /**
     * Bản ghi chưa lưu thì save() persist thẳng (bỏ câu SELECT của merge). Bản ghi đã lưu/đã nạp phải trả false,
     * nếu không delete() của Spring Data bỏ qua.
     */
    @Override
    public boolean isNew() {
        return !persisted;
    }

    @PostLoad
    @PostPersist
    void markPersisted() {
        this.persisted = true;
    }
}
