package lms.system.file.application;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lms.system.file.domain.StoredFile;

/** Metadata file của tenant hiện tại (lọc bằng @TenantId và RLS). */
public interface FileRepositoryPort {

    StoredFile save(StoredFile file);

    Optional<StoredFile> findById(UUID id);

    /** Mới nhất trước. */
    FilePage findPage(int page, int size);

    void deleteById(UUID id);

    record FilePage(List<StoredFile> items, int page, int size, long total) {
    }
}
