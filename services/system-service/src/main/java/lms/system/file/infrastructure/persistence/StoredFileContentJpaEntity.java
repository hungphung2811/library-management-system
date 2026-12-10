package lms.system.file.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import org.hibernate.annotations.TenantId;

/** Nội dung file khi lưu trong DB (system V7, bytea). Tách khỏi stored_files để danh sách không nạp nội dung. */
@Entity
@Table(name = "stored_file_contents")
class StoredFileContentJpaEntity {

    @Id
    @Column(name = "object_key", length = 300)
    private String objectKey;

    @TenantId
    @Column(name = "tenant_id", nullable = false, updatable = false)
    private UUID tenantId;

    @Column(name = "content_type", nullable = false, updatable = false, length = 100)
    private String contentType;

    @Column(nullable = false, updatable = false)
    private byte[] content;

    protected StoredFileContentJpaEntity() {
    }

    StoredFileContentJpaEntity(String objectKey, String contentType, byte[] content) {
        this.objectKey = objectKey;
        this.contentType = contentType;
        this.content = content;
    }

    String contentType() {
        return contentType;
    }

    byte[] content() {
        return content;
    }
}
