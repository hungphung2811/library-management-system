package lms.system.file.application;

import java.util.List;
import java.util.UUID;
import lms.system.file.domain.FileErrorCode;
import lms.system.file.domain.FileException;
import lms.system.file.domain.StoredFile;

public class QueryFilesUseCase {

    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 100;

    private final FileRepositoryPort repository;
    private final FileStorages storages;

    public QueryFilesUseCase(FileRepositoryPort repository, FileStorages storages) {
        this.repository = repository;
        this.storages = storages;
    }

    public Result list(Integer page, Integer size) {
        int p = page == null ? 0 : Math.max(page, 0);
        int s = size == null ? DEFAULT_SIZE : Math.min(Math.max(size, 1), MAX_SIZE);
        FileRepositoryPort.FilePage found = repository.findPage(p, s);
        return new Result(found.items().stream().map(this::view).toList(), found.page(), found.size(), found.total());
    }

    public FileView get(UUID id) {
        return view(repository.findById(id)
                .orElseThrow(() -> new FileException(FileErrorCode.FILE_NOT_FOUND, "Không tìm thấy file")));
    }

    private FileView view(StoredFile file) {
        return new FileView(file, storages.of(file.storage()).publicUrl(file.objectKey()));
    }

    public record Result(List<FileView> items, int page, int size, long total) {
    }
}
