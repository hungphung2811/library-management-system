package lms.system.file;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.UUID;
import lms.security.permission.PermissionAutoConfiguration;
import lms.security.permission.PermissionKeyRegistrar;
import lms.system.config.SecurityConfiguration;
import lms.system.file.application.DeleteFileUseCase;
import lms.system.file.application.FileContentPort;
import lms.system.file.application.FileView;
import lms.system.file.application.QueryFilesUseCase;
import lms.system.file.application.ReadFileContentUseCase;
import lms.system.file.application.UploadFileUseCase;
import lms.system.file.domain.FileErrorCode;
import lms.system.file.domain.FileException;
import lms.system.file.domain.FileType;
import lms.system.file.domain.StorageBackend;
import lms.system.file.domain.StoredFile;
import lms.system.file.infrastructure.web.FileContentController;
import lms.system.file.infrastructure.web.StoredFileController;
import lms.tenant.TenantAutoConfiguration;
import lms.tenant.TenantContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** Xác thực, khóa quyền động, hợp đồng JSON và mã lỗi của API file. Không cần Docker. */
@WebMvcTest({StoredFileController.class, FileContentController.class})
@Import({SecurityConfiguration.class, PermissionAutoConfiguration.class, TenantAutoConfiguration.class})
@TestPropertySource(properties = {"app.security.enabled=true", "lms.security.permission.enabled=true",
        "lms.security.permission.require-tenant=true"})
class FileWebTest {

    private static final UUID TENANT = UUID.fromString("00000000-0000-0000-0000-0000000000d1");

    @Autowired MockMvc mvc;

    @MockitoBean UploadFileUseCase upload;
    @MockitoBean QueryFilesUseCase query;
    @MockitoBean DeleteFileUseCase delete;
    @MockitoBean ReadFileContentUseCase read;
    @MockitoBean JwtDecoder jwtDecoder;
    @MockitoBean PermissionKeyRegistrar permissionKeyRegistrar;

    private static final MockMultipartFile FILE = new MockMultipartFile("file", "bia.png", "image/png",
            new byte[] {1, 2, 3});

    private static RequestPostProcessor admin() {
        return jwt().jwt(j -> j.subject(UUID.randomUUID().toString()).claim("tenantId", TENANT.toString())
                .claim("admin", true));
    }

    private static RequestPostProcessor userWithoutPermission() {
        return jwt().jwt(j -> j.subject(UUID.randomUUID().toString()).claim("tenantId", TENANT.toString()));
    }

    @Test
    void khongTokenBi401VaKhongCoQuyenBi403() throws Exception {
        mvc.perform(multipart("/internal/files").file(FILE)).andExpect(status().isUnauthorized());
        mvc.perform(multipart("/internal/files").file(FILE).with(userWithoutPermission()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/internal/files").with(userWithoutPermission())).andExpect(status().isForbidden());
        verifyNoInteractions(upload, query, delete);
    }

    @Test
    void adminUploadNhan201VaKhongLoKhoaObjectHayTenant() throws Exception {
        StoredFile stored = StoredFile.create(UUID.randomUUID(), TENANT, FileType.PNG, "bia.png", 3, StorageBackend.DATABASE, null,
                Instant.parse("2026-12-05T00:00:00Z"));
        when(upload.execute(eq(TENANT), any(), eq("bia.png"), any()))
                .thenReturn(new FileView(stored, "https://files.test/x.png"));

        mvc.perform(multipart("/internal/files").file(FILE).with(admin()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("bia.png"))
                .andExpect(jsonPath("$.url").value("https://files.test/x.png"))
                .andExpect(jsonPath("$.objectKey").doesNotExist())
                .andExpect(jsonPath("$.tenantId").doesNotExist());
    }

    @Test
    void maLoiNghiepVuThanhDungHttpStatus() throws Exception {
        when(upload.execute(any(), any(), any(), any()))
                .thenThrow(new FileException(FileErrorCode.FILE_TYPE_NOT_ALLOWED, "x"));

        mvc.perform(multipart("/internal/files").file(FILE).with(admin()))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code").value("FILE_TYPE_NOT_ALLOWED"));
    }

    @Test
    void linkNoiDungCongKhaiKhongCanTokenVaBindTenantTheoDuongDan() throws Exception {
        UUID id = UUID.randomUUID();
        AtomicReference<UUID> boundTenant = new AtomicReference<>();
        when(read.read("tenants/" + TENANT + "/" + id + ".png")).thenAnswer(inv -> {
            boundTenant.set(TenantContext.current().orElse(null));
            return Optional.of(new FileContentPort.FileContent("image/png", new byte[] {9, 8}));
        });

        mvc.perform(get("/internal/files/content/tenants/" + TENANT + "/" + id + ".png"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/png"))
                .andExpect(header().string("Cache-Control", "max-age=86400, public"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(content().bytes(new byte[] {9, 8}));
        org.assertj.core.api.Assertions.assertThat(boundTenant.get()).isEqualTo(TENANT);
        org.assertj.core.api.Assertions.assertThat(TenantContext.current()).isEmpty();
    }

    @Test
    void linkNoiDungSaiDangHoacKhongCoThi404() throws Exception {
        UUID id = UUID.randomUUID();
        when(read.read(any())).thenReturn(Optional.empty());

        mvc.perform(get("/internal/files/content/tenants/" + TENANT + "/" + id + ".png"))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("FILE_NOT_FOUND"));
        mvc.perform(get("/internal/files/content/tenants/" + TENANT + "/" + id + ".svg"))
                .andExpect(status().isNotFound());
        mvc.perform(get("/internal/files/content/tenants/" + TENANT + "/abc.png"))
                .andExpect(status().isNotFound());
        mvc.perform(get("/internal/files/content/tenants/khong-phai-uuid/" + id + ".png"))
                .andExpect(status().is4xxClientError());
    }
}
