package lms.system.file.infrastructure.storage;

import lms.system.file.application.ObjectStoragePort;
import lms.system.file.domain.FileErrorCode;
import lms.system.file.domain.FileException;
import lms.system.file.domain.StorageBackend;

/**
 * Thay cho R2 khi chưa cấu hình (file đã lưu ở R2 nhưng nay thiếu khóa, hoặc ép lms.system.files.storage=r2):
 * upload và xóa báo 503; đọc metadata vẫn được, url là null.
 */
public class UnconfiguredObjectStorage implements ObjectStoragePort {

    @Override
    public StorageBackend backend() {
        return StorageBackend.R2;
    }

    @Override
    public void put(String key, byte[] content, String contentType) {
        throw notConfigured();
    }

    @Override
    public void delete(String key) {
        throw notConfigured();
    }

    @Override
    public String publicUrl(String key) {
        return null;
    }

    private static FileException notConfigured() {
        return new FileException(FileErrorCode.STORAGE_NOT_CONFIGURED, "Chưa cấu hình kho lưu trữ file");
    }
}
