package lms.system.file.application;

import java.util.Optional;

/** Đọc nội dung file lưu trong DB, theo tenant đang bind (RLS). */
public interface FileContentPort {

    Optional<FileContent> read(String objectKey);

    record FileContent(String contentType, byte[] content) {
    }
}
