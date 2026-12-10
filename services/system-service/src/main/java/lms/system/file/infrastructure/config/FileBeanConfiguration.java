package lms.system.file.infrastructure.config;

import java.time.Clock;
import java.util.List;
import java.util.Locale;
import lms.system.file.application.DeleteFileUseCase;
import lms.system.file.application.FileRepositoryPort;
import lms.system.file.application.FileStorages;
import lms.system.file.application.ObjectStoragePort;
import lms.system.file.application.QueryFilesUseCase;
import lms.system.file.application.ReadFileContentUseCase;
import lms.system.file.application.UploadFileUseCase;
import lms.system.file.infrastructure.persistence.DatabaseObjectStorage;
import lms.system.file.infrastructure.storage.R2ObjectStorage;
import lms.system.file.infrastructure.storage.R2Properties;
import lms.system.file.infrastructure.storage.UnconfiguredObjectStorage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.unit.DataSize;

/**
 * Composition root của context file (Clock do context menu cung cấp). Nơi upload theo lms.system.files.storage:
 * auto (R2 nếu đủ cấu hình, không thì DB), r2, database.
 */
@Configuration
@EnableConfigurationProperties(R2Properties.class)
public class FileBeanConfiguration {

    private static final Logger log = LoggerFactory.getLogger(FileBeanConfiguration.class);

    /** R2 thật nếu đủ cấu hình, không thì bản báo 503 (file cũ ở R2 vẫn liệt kê được). Spring gọi close khi tắt. */
    @Bean
    ObjectStoragePort r2ObjectStorage(R2Properties properties) {
        return properties.missing().isEmpty() ? new R2ObjectStorage(properties) : new UnconfiguredObjectStorage();
    }

    @Bean
    FileStorages fileStorages(@Qualifier("r2ObjectStorage") ObjectStoragePort r2, DatabaseObjectStorage database,
                              R2Properties properties,
                              @Value("${lms.system.files.storage:auto}") String mode) {
        List<String> missing = properties.missing();
        ObjectStoragePort target = switch (mode.trim().toLowerCase(Locale.ROOT)) {
            case "r2" -> {
                if (!missing.isEmpty()) {
                    log.warn("lms.system.files.storage=r2 nhưng thiếu {}: upload sẽ trả 503", String.join(", ", missing));
                }
                yield r2;
            }
            case "database" -> database;
            case "auto" -> {
                if (missing.isEmpty()) {
                    yield r2;
                }
                log.info("Chưa cấu hình R2 (thiếu {}): file upload được lưu trong system_db", String.join(", ", missing));
                yield database;
            }
            default -> throw new IllegalStateException(
                    "lms.system.files.storage chỉ nhận auto, r2 hoặc database: " + mode);
        };
        return new FileStorages(target, List.of(r2, database));
    }

    @Bean
    UploadFileUseCase uploadFileUseCase(FileRepositoryPort repository, FileStorages storages, Clock clock,
                                        @Value("${lms.system.files.max-size:5MB}") DataSize maxSize) {
        return new UploadFileUseCase(repository, storages, clock, maxSize.toBytes());
    }

    @Bean
    QueryFilesUseCase queryFilesUseCase(FileRepositoryPort repository, FileStorages storages) {
        return new QueryFilesUseCase(repository, storages);
    }

    @Bean
    DeleteFileUseCase deleteFileUseCase(FileRepositoryPort repository, FileStorages storages) {
        return new DeleteFileUseCase(repository, storages);
    }

    @Bean
    ReadFileContentUseCase readFileContentUseCase(DatabaseObjectStorage database) {
        return new ReadFileContentUseCase(database);
    }
}
