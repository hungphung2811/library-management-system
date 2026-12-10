package lms.system.file.application;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import lms.system.file.domain.FileErrorCode;
import lms.system.file.domain.FileException;
import lms.system.file.domain.StorageBackend;

/** Chọn nơi lưu: file mới vào {@code uploadTarget}; file đã có đọc/xóa theo nơi lưu ghi trên chính nó. */
public class FileStorages {

    private final ObjectStoragePort uploadTarget;
    private final Map<StorageBackend, ObjectStoragePort> byBackend = new EnumMap<>(StorageBackend.class);

    public FileStorages(ObjectStoragePort uploadTarget, List<ObjectStoragePort> all) {
        this.uploadTarget = uploadTarget;
        all.forEach(s -> byBackend.put(s.backend(), s));
        byBackend.put(uploadTarget.backend(), uploadTarget);
    }

    public ObjectStoragePort forUpload() {
        return uploadTarget;
    }

    public ObjectStoragePort of(StorageBackend backend) {
        ObjectStoragePort storage = byBackend.get(backend);
        if (storage == null) {
            throw new FileException(FileErrorCode.STORAGE_NOT_CONFIGURED, "Chưa cấu hình kho lưu trữ file");
        }
        return storage;
    }
}
