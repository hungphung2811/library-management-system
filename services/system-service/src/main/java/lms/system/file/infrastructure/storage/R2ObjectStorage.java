package lms.system.file.infrastructure.storage;

import java.net.URI;
import java.time.Duration;
import lms.system.file.application.ObjectStoragePort;
import lms.system.file.domain.FileErrorCode;
import lms.system.file.domain.FileException;
import lms.system.file.domain.StorageBackend;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.checksums.RequestChecksumCalculation;
import software.amazon.awssdk.core.checksums.ResponseChecksumValidation;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

/** Cloudflare R2 qua API tương thích S3: region "auto", đường dẫn kiểu path. */
public class R2ObjectStorage implements ObjectStoragePort, AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(R2ObjectStorage.class);

    /** Khóa object không bao giờ được dùng lại; 1 ngày để file đã xóa không nằm lâu trong cache trình duyệt/CDN. */
    private static final String CACHE_CONTROL = "public, max-age=86400";

    private final R2Properties properties;
    private final S3Client client;

    public R2ObjectStorage(R2Properties properties) {
        this.properties = properties;
        this.client = S3Client.builder()
                .endpointOverride(URI.create(properties.resolvedEndpoint()))
                .region(Region.of("auto"))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(properties.accessKeyId(), properties.secretAccessKey())))
                .forcePathStyle(true)
                // R2 không hỗ trợ đủ checksum mặc định của SDK từ 2.30: chỉ tính khi API bắt buộc
                .requestChecksumCalculation(RequestChecksumCalculation.WHEN_REQUIRED)
                .responseChecksumValidation(ResponseChecksumValidation.WHEN_REQUIRED)
                .httpClientBuilder(UrlConnectionHttpClient.builder()
                        .connectionTimeout(Duration.ofSeconds(3))
                        .socketTimeout(Duration.ofSeconds(20)))
                // Dưới read-timeout 30 s của lms-api để người dùng nhận được lỗi đúng
                .overrideConfiguration(c -> c.apiCallTimeout(Duration.ofSeconds(25)))
                .build();
    }

    @Override
    public StorageBackend backend() {
        return StorageBackend.R2;
    }

    @Override
    public void put(String key, byte[] content, String contentType) {
        try {
            client.putObject(r -> r.bucket(properties.bucket()).key(key).contentType(contentType)
                    .cacheControl(CACHE_CONTROL), RequestBody.fromBytes(content));
        } catch (SdkException e) {
            throw unavailable("đưa lên", key, e);
        }
    }

    @Override
    public void delete(String key) {
        try {
            client.deleteObject(r -> r.bucket(properties.bucket()).key(key));
        } catch (SdkException e) {
            throw unavailable("xóa", key, e);
        }
    }

    @Override
    public String publicUrl(String key) {
        return properties.publicBaseUrl() + "/" + key;
    }

    @Override
    public void close() {
        client.close();
    }

    private static FileException unavailable(String action, String key, SdkException cause) {
        log.error("R2: không {} được object {}", action, key, cause);
        return new FileException(FileErrorCode.STORAGE_UNAVAILABLE, "Kho lưu trữ file tạm thời không khả dụng", cause);
    }
}
