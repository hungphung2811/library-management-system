package lms.system.file.application;

import lms.system.file.domain.StorageBackend;

/** Nơi giữ nội dung file (R2 hoặc DB). Lỗi ném FileException (STORAGE_NOT_CONFIGURED hoặc STORAGE_UNAVAILABLE). */
public interface ObjectStoragePort {

    StorageBackend backend();

    void put(String key, byte[] content, String contentType);

    /** Xóa object; object không còn thì coi như thành công. */
    void delete(String key);

    /** URL công khai, null nếu nơi lưu chưa được cấu hình. */
    String publicUrl(String key);
}
