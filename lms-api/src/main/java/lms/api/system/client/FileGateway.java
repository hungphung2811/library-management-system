package lms.api.system.client;

import java.io.IOException;
import java.util.UUID;
import lms.api.imports.ImportForwarder;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.util.UriComponentsBuilder;

/** Chuyển tiếp API file sang system-service, giữ nguyên trạng thái và byte phản hồi (timeout dài như nhập Excel). */
public class FileGateway {

    private final RestClient client;
    private final ImportForwarder forwarder;

    public FileGateway(RestClient client) {
        this.client = client;
        this.forwarder = new ImportForwarder(client);
    }

    public ResponseEntity<byte[]> upload(MultipartFile file) throws IOException {
        return forwarder.upload("/internal/files", file);
    }

    public ResponseEntity<byte[]> list(Integer page, Integer size) {
        UriComponentsBuilder uri = UriComponentsBuilder.fromPath("/internal/files");
        if (page != null) uri.queryParam("page", page);
        if (size != null) uri.queryParam("size", size);
        return forwarder.download(uri.toUriString());
    }

    public ResponseEntity<byte[]> get(UUID id) {
        return forwarder.download("/internal/files/" + id);
    }

    public ResponseEntity<byte[]> delete(UUID id) {
        return forwarder.delete("/internal/files/" + id);
    }

    /** Nội dung file lưu trong DB; giữ Content-Type và Cache-Control của system-service. */
    public ResponseEntity<byte[]> content(UUID tenantId, String fileName) {
        ResponseEntity<byte[]> upstream = client.get()
                .uri("/internal/files/content/tenants/{tenantId}/{fileName}", tenantId, fileName)
                .retrieve().toEntity(byte[].class);
        HttpHeaders headers = new HttpHeaders();
        if (upstream.getHeaders().getContentType() != null) {
            headers.setContentType(upstream.getHeaders().getContentType());
        }
        for (String name : new String[] {HttpHeaders.CACHE_CONTROL, HttpHeaders.CONTENT_DISPOSITION}) {
            String value = upstream.getHeaders().getFirst(name);
            if (value != null) headers.set(name, value);
        }
        return ResponseEntity.status(upstream.getStatusCode()).headers(headers).body(upstream.getBody());
    }
}
