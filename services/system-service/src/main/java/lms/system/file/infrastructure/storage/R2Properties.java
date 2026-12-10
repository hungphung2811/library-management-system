package lms.system.file.infrastructure.storage;

import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Cấu hình Cloudflare R2 (lms.system.files.r2.*, biến môi trường R2_*). Bí mật chỉ đặt qua môi trường.
 *
 * @param endpoint      bỏ trống thì suy ra https://{accountId}.r2.cloudflarestorage.com; đặt khi bucket theo
 *                      jurisdiction (ví dụ EU) hoặc thử với kho tương thích S3 khác
 * @param publicBaseUrl địa chỉ công khai của bucket (custom domain hoặc r2.dev), không có dấu / cuối
 */
@ConfigurationProperties(prefix = "lms.system.files.r2")
public record R2Properties(String accountId, String endpoint, String accessKeyId, String secretAccessKey,
                           String bucket, String publicBaseUrl) {

    public R2Properties {
        accountId = trim(accountId);
        endpoint = trim(endpoint);
        accessKeyId = trim(accessKeyId);
        secretAccessKey = trim(secretAccessKey);
        bucket = trim(bucket);
        publicBaseUrl = trim(publicBaseUrl).replaceAll("/+$", "");
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }

    String resolvedEndpoint() {
        return endpoint.isEmpty() ? "https://" + accountId + ".r2.cloudflarestorage.com" : endpoint;
    }

    /** Tên biến môi trường còn thiếu; rỗng nghĩa là cấu hình đủ. */
    public List<String> missing() {
        List<String> out = new ArrayList<>();
        if (accountId.isEmpty() && endpoint.isEmpty()) out.add("R2_ACCOUNT_ID");
        if (accessKeyId.isEmpty()) out.add("R2_ACCESS_KEY_ID");
        if (secretAccessKey.isEmpty()) out.add("R2_SECRET_ACCESS_KEY");
        if (bucket.isEmpty()) out.add("R2_BUCKET");
        if (publicBaseUrl.isEmpty()) out.add("R2_PUBLIC_BASE_URL");
        return out;
    }

    /** Không để lộ khóa khi bị ghi log. */
    @Override
    public String toString() {
        return "R2Properties[bucket=" + bucket + ", publicBaseUrl=" + publicBaseUrl + "]";
    }
}
