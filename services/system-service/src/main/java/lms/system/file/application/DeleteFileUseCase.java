package lms.system.file.application;

import java.util.UUID;
import lms.system.file.domain.FileErrorCode;
import lms.system.file.domain.FileException;
import lms.system.file.domain.StoredFile;

/** Xóa nội dung trước, metadata sau: nơi lưu lỗi thì metadata còn nguyên để xóa lại (xóa nội dung là idempotent). */
public class DeleteFileUseCase {

    private final FileRepositoryPort repository;
    private final FileStorages storages;

    public DeleteFileUseCase(FileRepositoryPort repository, FileStorages storages) {
        this.repository = repository;
        this.storages = storages;
    }

    public void execute(UUID id) {
        StoredFile file = repository.findById(id)
                .orElseThrow(() -> new FileException(FileErrorCode.FILE_NOT_FOUND, "Không tìm thấy file"));
        storages.of(file.storage()).delete(file.objectKey());
        repository.deleteById(id);
    }
}
