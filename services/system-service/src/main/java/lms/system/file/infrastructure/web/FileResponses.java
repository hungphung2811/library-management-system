package lms.system.file.infrastructure.web;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lms.system.file.application.FileView;
import lms.system.file.application.QueryFilesUseCase;

/** Hợp đồng JSON của API file. Không trả khóa object hay tenantId. */
public final class FileResponses {

    private FileResponses() {
    }

    public record File(UUID id, String name, String contentType, long sizeBytes, String url, UUID createdBy,
                       Instant createdAt) {
        static File from(FileView view) {
            var f = view.file();
            return new File(f.id(), f.originalName(), f.contentType(), f.sizeBytes(), view.url(), f.createdBy(),
                    f.createdAt());
        }
    }

    public record FilePage(List<File> items, int page, int size, long total) {
        static FilePage from(QueryFilesUseCase.Result r) {
            return new FilePage(r.items().stream().map(File::from).toList(), r.page(), r.size(), r.total());
        }
    }
}
