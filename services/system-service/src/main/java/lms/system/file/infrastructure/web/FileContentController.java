package lms.system.file.infrastructure.web;

import java.time.Duration;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lms.security.permission.PublicEndpoint;
import lms.system.file.application.FileContentPort;
import lms.system.file.application.ReadFileContentUseCase;
import lms.system.file.domain.FileErrorCode;
import lms.system.file.domain.FileException;
import lms.system.file.domain.FileType;
import lms.system.file.domain.StoredFile;
import lms.tenant.TenantContext;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/**
 * Link công khai của file lưu trong DB (không cần đăng nhập, giống URL công khai của R2). Tenant lấy từ đường dẫn và
 * chỉ dùng để bind RLS cho đúng lần đọc này; tên file phải đúng dạng khóa do server sinh ({uuid}.{ext}).
 */
@PublicEndpoint
@RestController
public class FileContentController {

    private static final Pattern FILE_NAME = Pattern.compile("([0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12})"
            + "\\.([a-z]{3,4})");

    private final ReadFileContentUseCase contents;

    public FileContentController(ReadFileContentUseCase contents) {
        this.contents = contents;
    }

    @GetMapping("/internal/files/content/tenants/{tenantId}/{fileName:.+}")
    public ResponseEntity<byte[]> content(@PathVariable UUID tenantId, @PathVariable String fileName) {
        Matcher m = FILE_NAME.matcher(fileName);
        FileType type = m.matches() ? FileType.fromExtension(m.group(2)).orElse(null) : null;
        if (type == null) {
            throw notFound();
        }
        String key = StoredFile.objectKey(tenantId, UUID.fromString(m.group(1)), type);
        FileContentPort.FileContent found = TenantContext.callAs(tenantId, () -> contents.read(key))
                .orElseThrow(FileContentController::notFound);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(found.contentType()))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(1)).cachePublic())
                .header("X-Content-Type-Options", "nosniff")
                .header("Content-Disposition", "inline")
                .body(found.content());
    }

    private static FileException notFound() {
        return new FileException(FileErrorCode.FILE_NOT_FOUND, "Không tìm thấy file");
    }
}
