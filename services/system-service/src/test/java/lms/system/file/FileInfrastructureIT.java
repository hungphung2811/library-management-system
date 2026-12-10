package lms.system.file;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.Instant;
import java.util.UUID;
import lms.security.permission.PermissionKeyRegistrar;
import lms.system.file.application.FileRepositoryPort;
import lms.system.file.domain.FileType;
import lms.system.file.domain.StorageBackend;
import lms.system.file.domain.StoredFile;
import lms.tenant.TenantContext;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Cần Docker. Chạy: mvn -pl services/system-service -am test -Dtest=FileInfrastructureIT
 * -Dsurefire.failIfNoSpecifiedTests=false (Docker 29 thêm -DargLine=-Dapi.version=1.44).
 *
 * <p>Postgres thật, ứng dụng chạy bằng system_app (chịu RLS), không cấu hình R2 nên file lưu trong DB: kiểm V7 khớp
 * entity, luồng upload/xem công khai/xóa qua HTTP và cách ly tenant.
 */
@SpringBootTest(properties = {
        "app.security.enabled=true",
        "lms.security.permission.enabled=true",
        "migration.run-on-startup=false",
        "lms.system.menu.cache.enabled=false",
        "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:1/jwks.json"})
@AutoConfigureMockMvc
@Testcontainers
class FileInfrastructureIT {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 7, 7, 7};

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) throws Exception {
        try (Connection c = DriverManager.getConnection(postgres.getJdbcUrl(), postgres.getUsername(),
                postgres.getPassword()); Statement s = c.createStatement()) {
            s.execute("CREATE ROLE system_app LOGIN PASSWORD 'system_app' NOSUPERUSER NOBYPASSRLS");
        }
        Flyway.configure().dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())
                .locations("classpath:db/migration/system").load().migrate();
        r.add("spring.datasource.url", postgres::getJdbcUrl);
        r.add("spring.datasource.username", () -> "system_app");
        r.add("spring.datasource.password", () -> "system_app");
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired FileRepositoryPort repository;
    @MockitoBean PermissionKeyRegistrar permissionKeyRegistrar;

    private static RequestPostProcessor admin(UUID tenant) {
        return jwt().jwt(j -> j.subject(UUID.randomUUID().toString()).claim("tenantId", tenant.toString())
                .claim("admin", true));
    }

    @Test
    void uploadXemCongKhaiVaXoaQuaDbKhiChuaCoR2() throws Exception {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        JsonNode created = json.readTree(mvc.perform(multipart("/internal/files")
                        .file(new MockMultipartFile("file", "bia.png", "image/png", PNG)).with(admin(a)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        String id = created.get("id").asText();
        String url = created.get("url").asText();
        assertThat(url).isEqualTo("/api/files/content/tenants/" + a + "/" + id + ".png");
        String internal = url.replace("/api/files/content/", "/internal/files/content/");

        // Link công khai: không token vẫn xem được, đúng byte
        mvc.perform(get(internal)).andExpect(status().isOk()).andExpect(content().bytes(PNG))
                .andExpect(content().contentType("image/png"));
        // Đổi tenant trong đường dẫn: RLS không cho thấy
        mvc.perform(get("/internal/files/content/tenants/" + b + "/" + id + ".png")).andExpect(status().isNotFound());
        // Tenant khác không thấy/xóa được metadata
        mvc.perform(get("/internal/files/" + id).with(admin(b))).andExpect(status().isNotFound());
        mvc.perform(delete("/internal/files/" + id).with(admin(b))).andExpect(status().isNotFound());
        mvc.perform(get("/internal/files").with(admin(a))).andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.items[0].url").value(url));

        mvc.perform(delete("/internal/files/" + id).with(admin(a))).andExpect(status().isNoContent());
        mvc.perform(get(internal)).andExpect(status().isNotFound());
        mvc.perform(get("/internal/files/" + id).with(admin(a))).andExpect(status().isNotFound());
    }

    @Test
    void metadataGiuNoiLuuVaCachLyTheoTenant() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        StoredFile file = StoredFile.create(UUID.randomUUID(), a, FileType.PNG, "bìa.png", 10, StorageBackend.R2, null,
                Instant.parse("2026-12-05T00:00:00Z"));

        TenantContext.runAs(a, () -> repository.save(file));

        TenantContext.runAs(a, () -> assertThat(repository.findById(file.id())).contains(file));
        TenantContext.runAs(b, () -> {
            assertThat(repository.findById(file.id())).isEmpty();
            assertThat(repository.findPage(0, 20).total()).isZero();
            repository.deleteById(file.id());
        });
        TenantContext.runAs(a, () -> {
            assertThat(repository.findById(file.id())).as("tenant khác không xóa được").isPresent();
            repository.deleteById(file.id());
            assertThat(repository.findById(file.id())).as("delete phải xóa thật").isEmpty();
        });
    }
}
