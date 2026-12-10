package lms.system.file.domain;

import java.time.Instant;
import java.util.UUID;

/** Thông tin một file đã lưu. Nội dung nằm ở nơi lưu {@code storage}, bảng stored_files chỉ giữ metadata. */
public record StoredFile(UUID id, UUID tenantId, String objectKey, String originalName, String contentType,
                         long sizeBytes, StorageBackend storage, UUID createdBy, Instant createdAt) {

    public static final int MAX_NAME_LENGTH = 255;

    /** File mới: khóa object do server sinh, không chứa tên người dùng đặt. */
    public static StoredFile create(UUID id, UUID tenantId, FileType type, String originalName, long sizeBytes,
                                    StorageBackend storage, UUID createdBy, Instant now) {
        return new StoredFile(id, tenantId, objectKey(tenantId, id, type), cleanName(originalName, type),
                type.contentType(), sizeBytes, storage, createdBy, now);
    }

    /** Khóa object {@code tenants/{tenantId}/{id}.{ext}}: tenant đứng đầu để đọc công khai biết tenant cần bind. */
    public static String objectKey(UUID tenantId, UUID id, FileType type) {
        return "tenants/" + tenantId + "/" + id + "." + type.extension();
    }

    /** Tên hiển thị: bỏ phần thư mục và ký tự điều khiển, cắt còn tối đa 255 ký tự. */
    static String cleanName(String name, FileType type) {
        String base = name == null ? "" : name.substring(Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\')) + 1);
        String cleaned = base.replaceAll("\\p{Cntrl}", "").strip();
        if (cleaned.isEmpty()) {
            return "file." + type.extension();
        }
        if (cleaned.length() <= MAX_NAME_LENGTH) {
            return cleaned;
        }
        int end = Character.isHighSurrogate(cleaned.charAt(MAX_NAME_LENGTH - 1)) ? MAX_NAME_LENGTH - 1 : MAX_NAME_LENGTH;
        return cleaned.substring(0, end);
    }
}
