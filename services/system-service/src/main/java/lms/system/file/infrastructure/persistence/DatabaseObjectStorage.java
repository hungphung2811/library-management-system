package lms.system.file.infrastructure.persistence;

import java.util.Optional;
import lms.system.file.application.FileContentPort;
import lms.system.file.application.ObjectStoragePort;
import lms.system.file.domain.StorageBackend;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Nơi lưu dự phòng khi chưa có R2: nội dung nằm ở bảng stored_file_contents (system_db) và được phục vụ công khai
 * qua {@code {public-base-url}/{objectKey}} (mặc định /api/files/content, đi qua nginx và lms-api).
 */
@Component
public class DatabaseObjectStorage implements ObjectStoragePort, FileContentPort {

    private final SpringDataStoredFileContentRepository jpa;
    private final String publicBaseUrl;

    DatabaseObjectStorage(SpringDataStoredFileContentRepository jpa,
                          @Value("${lms.system.files.database.public-base-url:/api/files/content}") String publicBaseUrl) {
        this.jpa = jpa;
        this.publicBaseUrl = publicBaseUrl.trim().replaceAll("/+$", "");
    }

    @Override
    public StorageBackend backend() {
        return StorageBackend.DATABASE;
    }

    @Override
    public void put(String key, byte[] content, String contentType) {
        jpa.saveAndFlush(new StoredFileContentJpaEntity(key, contentType, content));
    }

    @Override
    public void delete(String key) {
        jpa.deleteById(key);
    }

    @Override
    public String publicUrl(String key) {
        return publicBaseUrl + "/" + key;
    }

    @Override
    public Optional<FileContent> read(String objectKey) {
        return jpa.findById(objectKey).map(e -> new FileContent(e.contentType(), e.content()));
    }
}
