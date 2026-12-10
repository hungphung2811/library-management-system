package lms.system.file.application;

import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import lms.system.file.domain.FileErrorCode;
import lms.system.file.domain.FileException;
import lms.system.file.domain.FileType;
import lms.system.file.domain.StoredFile;

/**
 * Lưu nội dung vào nơi lưu đang dùng rồi ghi metadata. Không mở transaction quanh lời gọi mạng; ghi metadata lỗi thì
 * xóa nội dung vừa lưu để không để lại file công khai không ai quản lý.
 */
public class UploadFileUseCase {

    private final FileRepositoryPort repository;
    private final FileStorages storages;
    private final Clock clock;
    private final long maxSizeBytes;

    public UploadFileUseCase(FileRepositoryPort repository, FileStorages storages, Clock clock, long maxSizeBytes) {
        this.repository = repository;
        this.storages = storages;
        this.clock = clock;
        this.maxSizeBytes = maxSizeBytes;
    }

    public FileView execute(UUID tenantId, UUID actor, String originalName, byte[] content) {
        if (content == null || content.length == 0) {
            throw new FileException(FileErrorCode.FILE_EMPTY, "Chưa chọn file hoặc file rỗng");
        }
        if (content.length > maxSizeBytes) {
            throw new FileException(FileErrorCode.FILE_TOO_LARGE,
                    "File vượt quá " + maxSizeBytes / (1024 * 1024) + " MB");
        }
        FileType type = FileType.detect(content).orElseThrow(() -> new FileException(
                FileErrorCode.FILE_TYPE_NOT_ALLOWED, "Chỉ nhận ảnh JPG, PNG, GIF, WEBP hoặc file PDF"));
        ObjectStoragePort storage = storages.forUpload();
        StoredFile file = StoredFile.create(UUID.randomUUID(), tenantId, type, originalName, content.length,
                storage.backend(), actor, clock.instant().truncatedTo(ChronoUnit.MICROS));
        storage.put(file.objectKey(), content, file.contentType());
        try {
            StoredFile saved = repository.save(file);
            return new FileView(saved, storage.publicUrl(saved.objectKey()));
        } catch (RuntimeException e) {
            try {
                storage.delete(file.objectKey());
            } catch (RuntimeException cleanup) {
                e.addSuppressed(cleanup);
            }
            throw e;
        }
    }
}
