package lms.system.file;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import lms.system.file.domain.FileErrorCode;
import lms.system.file.domain.FileException;
import lms.system.file.infrastructure.storage.R2ObjectStorage;
import lms.system.file.infrastructure.storage.R2Properties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Kiểm request SDK gửi đi bằng máy chủ HTTP giả; không chạm R2 thật. */
class R2ObjectStorageTest {

    private record Seen(String method, String path, String contentType, String cacheControl, String auth, String body) {
    }

    private final List<Seen> seen = new ArrayList<>();
    private volatile int status = 200;
    private HttpServer server;
    private R2ObjectStorage storage;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            var h = exchange.getRequestHeaders();
            seen.add(new Seen(exchange.getRequestMethod(), exchange.getRequestURI().getPath(),
                    h.getFirst("Content-Type"), h.getFirst("Cache-Control"), h.getFirst("Authorization"),
                    new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)));
            exchange.sendResponseHeaders(status, -1);
            exchange.close();
        });
        server.start();
        storage = new R2ObjectStorage(new R2Properties(null, "http://127.0.0.1:" + server.getAddress().getPort(),
                "key-id", "secret", "bucket-a", "https://files.test/"));
    }

    @AfterEach
    void stop() {
        storage.close();
        server.stop(0);
    }

    @Test
    void putGuiDungDuongDanKieuPathVaNoiDungKhongBocChunk() {
        storage.put("tenants/t/a.pdf", "%PDF-x".getBytes(StandardCharsets.UTF_8), "application/pdf");

        Seen request = seen.get(0);
        assertThat(request.method()).isEqualTo("PUT");
        assertThat(request.path()).isEqualTo("/bucket-a/tenants/t/a.pdf");
        assertThat(request.contentType()).isEqualTo("application/pdf");
        assertThat(request.cacheControl()).isEqualTo("public, max-age=86400");
        assertThat(request.auth()).contains("Credential=key-id/", "/auto/s3/aws4_request");
        assertThat(request.body()).contains("%PDF-x");
    }

    @Test
    void deleteVaUrlCongKhai() {
        status = 204;
        storage.delete("tenants/t/a.pdf");

        assertThat(seen.get(0).method()).isEqualTo("DELETE");
        assertThat(storage.publicUrl("tenants/t/a.pdf")).isEqualTo("https://files.test/tenants/t/a.pdf");
    }

    @Test
    void khoTraLoiThiBaoStorageUnavailable() {
        status = 403;

        assertThatThrownBy(() -> storage.put("k", new byte[] {1}, "image/png"))
                .isInstanceOfSatisfying(FileException.class,
                        e -> assertThat(e.code()).isEqualTo(FileErrorCode.STORAGE_UNAVAILABLE));
    }

    @Test
    void cauHinhThieuDuocLietKeTheoTenBienMoiTruongVaKhongLoKhoa() {
        R2Properties empty = new R2Properties(null, null, null, null, null, null);
        assertThat(empty.missing()).containsExactly("R2_ACCOUNT_ID", "R2_ACCESS_KEY_ID", "R2_SECRET_ACCESS_KEY",
                "R2_BUCKET", "R2_PUBLIC_BASE_URL");
        R2Properties full = new R2Properties("acc", "", "id", "s3cr3t", "b", "https://f");
        assertThat(full.missing()).isEmpty();
        assertThat(full.toString()).doesNotContain("s3cr3t");
    }
}
