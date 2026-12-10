package lms.system.file.application;

import java.util.Optional;

/** Phục vụ link công khai của file lưu trong DB. Người gọi phải bind tenant lấy từ khóa object. */
public class ReadFileContentUseCase {

    private final FileContentPort contents;

    public ReadFileContentUseCase(FileContentPort contents) {
        this.contents = contents;
    }

    public Optional<FileContentPort.FileContent> read(String objectKey) {
        return contents.read(objectKey);
    }
}
