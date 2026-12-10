package lms.system.file.infrastructure.web;

import java.io.IOException;
import java.util.UUID;
import lms.security.CurrentUser;
import lms.system.file.application.DeleteFileUseCase;
import lms.system.file.application.QueryFilesUseCase;
import lms.system.file.application.UploadFileUseCase;
import lms.tenant.TenantContext;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * File của tenant. Khóa quyền động StoredFileController/{uploadFile,listFiles,getFile,deleteFile} (ADR-0003):
 * admin dùng ngay, người khác cần được gán khóa. Đổi tên là role mất quyền.
 */
@RestController
@RequestMapping("/internal/files")
public class StoredFileController {

    private final UploadFileUseCase upload;
    private final QueryFilesUseCase query;
    private final DeleteFileUseCase delete;

    public StoredFileController(UploadFileUseCase upload, QueryFilesUseCase query, DeleteFileUseCase delete) {
        this.upload = upload;
        this.query = query;
        this.delete = delete;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public FileResponses.File uploadFile(@RequestParam(value = "file", required = false) MultipartFile file,
                                         @AuthenticationPrincipal Jwt jwt) throws IOException {
        UUID actor = jwt == null ? null : CurrentUser.from(jwt).userId();
        return FileResponses.File.from(upload.execute(TenantContext.require(), actor,
                file == null ? null : file.getOriginalFilename(), file == null ? null : file.getBytes()));
    }

    public record PageQuery(Integer page, Integer size) {
    }

    @GetMapping
    public FileResponses.FilePage listFiles(PageQuery q) {
        TenantContext.require();
        return FileResponses.FilePage.from(query.list(q.page(), q.size()));
    }

    @GetMapping("/{id}")
    public FileResponses.File getFile(@PathVariable UUID id) {
        TenantContext.require();
        return FileResponses.File.from(query.get(id));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteFile(@PathVariable UUID id) {
        TenantContext.require();
        delete.execute(id);
    }
}
