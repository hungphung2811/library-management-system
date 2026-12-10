package lms.api.system.web;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;
import lms.api.system.client.FileGateway;
import lms.common.kernel.ErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * File của tenant (R2 hoặc, khi chưa có R2, lưu trong system_db). system-service tự kiểm quyền và nội dung file.
 * {@code GET /api/files/content/**} công khai (link xem file lưu trong DB), còn lại cần đăng nhập.
 */
@RestController
@RequestMapping("/api/files")
public class FileController {

    /** Khớp khóa do server sinh; chặn sớm mọi đường dẫn khác trước khi gọi system-service. */
    private static final Pattern FILE_NAME = Pattern.compile("[0-9a-f-]{36}\\.[a-z]{3,4}");

    private final FileGateway files;

    public FileController(FileGateway files) {
        this.files = files;
    }

    @PostMapping(consumes = "multipart/form-data")
    public ResponseEntity<?> upload(@RequestParam(value = "file", required = false) MultipartFile file)
            throws IOException {
        if (file == null || file.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(ErrorResponse.of("FILE_EMPTY", "Chưa chọn file hoặc file rỗng"));
        }
        return files.upload(file);
    }

    public record PageQuery(Integer page, Integer size) {
    }

    @GetMapping
    public ResponseEntity<byte[]> list(PageQuery q) {
        return files.list(q.page(), q.size());
    }

    @GetMapping("/{id}")
    public ResponseEntity<byte[]> get(@PathVariable UUID id) {
        return files.get(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<byte[]> delete(@PathVariable UUID id) {
        return files.delete(id);
    }

    @GetMapping("/content/tenants/{tenantId}/{fileName:.+}")
    public ResponseEntity<?> content(@PathVariable UUID tenantId, @PathVariable String fileName) {
        if (!FILE_NAME.matcher(fileName).matches()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ErrorResponse.of("FILE_NOT_FOUND", "Không tìm thấy file"));
        }
        return files.content(tenantId, fileName);
    }
}
