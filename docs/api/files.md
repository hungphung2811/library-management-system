# API file (upload, lưu ở Cloudflare R2 hoặc trong DB)

Context `file` của system-service. File thuộc tenant, đi qua server (FE → nginx → lms-api → system-service) và được xem bằng URL công khai. Metadata ở bảng `stored_files` (system_db, RLS); cột `storage` ghi nơi giữ nội dung của từng file.

## Nơi lưu

| `LMS_FILES_STORAGE` | File mới lưu ở |
|---|---|
| `auto` (mặc định) | R2 nếu đủ các biến `R2_*`, không thì system_db |
| `r2` | R2 (thiếu cấu hình thì upload trả 503) |
| `database` | system_db |

- Lưu trong DB: nội dung nằm ở bảng `stored_file_contents` (bytea, RLS). Link công khai là `/api/files/content/tenants/{tenantId}/{id}.{ext}`, do system-service trả nội dung (đổi tiền tố bằng `LMS_FILES_PUBLIC_BASE_URL`).
- Đổi nơi lưu không ảnh hưởng file cũ: mỗi file đọc và xóa theo nơi lưu của chính nó. Chưa có công cụ chuyển file cũ từ DB sang R2.
- Lưu trong DB làm `system_db` lớn dần và tốn băng thông của backend: chỉ nên dùng tạm khi chưa có R2.

## Endpoint

| Method | Đường dẫn (FE) | Khóa quyền | Kết quả |
|---|---|---|---|
| POST | `/api/files` (multipart, part `file`) | `StoredFileController/uploadFile` | 201 + file |
| GET | `/api/files?page=0&size=20` | `StoredFileController/listFiles` | `{items, page, size, total}`, mới nhất trước, `size` tối đa 100 |
| GET | `/api/files/{id}` | `StoredFileController/getFile` | file |
| DELETE | `/api/files/{id}` | `StoredFileController/deleteFile` | 204 |
| GET | `/api/files/content/tenants/{tenantId}/{id}.{ext}` | công khai, không cần token | nội dung file lưu trong DB |

File: `{id, name, contentType, sizeBytes, url, createdBy, createdAt}`. Dùng thẳng `url` cho thẻ `<img>`/link, không tự ghép.

Admin của tenant dùng được ngay. Người khác cần được gán khóa (khóa tự đăng ký ở lần gọi đầu). Platform admin gửi header `X-Tenant-Id`.

```bash
curl -X POST http://localhost:8080/api/files -H "Authorization: Bearer $TOKEN" -F "file=@bia-sach.jpg"
```

## Giới hạn

- Tối đa 5 MB mỗi file.
- Chỉ JPG, PNG, GIF, WEBP, PDF, nhận dạng theo byte đầu của nội dung (không theo tên file hay Content-Type khai báo).
- Chưa có hạn mức dung lượng theo tenant.

## Mã lỗi

| HTTP | Mã | Khi nào |
|---|---|---|
| 400 | `FILE_EMPTY` | Thiếu part `file` hoặc file rỗng |
| 413 | `FILE_TOO_LARGE` | Quá 5 MB |
| 415 | `FILE_TYPE_NOT_ALLOWED` | Loại file không được phép |
| 404 | `FILE_NOT_FOUND` | Không có file này trong tenant |
| 503 | `STORAGE_NOT_CONFIGURED`, `STORAGE_UNAVAILABLE` | File ở R2 nhưng R2 chưa cấu hình, hoặc R2 lỗi (qua lms-api thành 502 `DEPENDENCY_ERROR`) |

## Cấu hình R2 (khi có)

1. Cloudflare dashboard → R2: tạo bucket.
2. Bật truy cập công khai cho bucket: gắn custom domain (nên dùng cho production) hoặc bật địa chỉ `r2.dev` (có giới hạn tốc độ, chỉ để thử).
3. Tạo R2 API token quyền Object Read & Write, giới hạn ở bucket đó.
4. Đặt biến môi trường cho system-service:

| Biến | Giá trị |
|---|---|
| `R2_ACCOUNT_ID` | Account ID của Cloudflare |
| `R2_ACCESS_KEY_ID`, `R2_SECRET_ACCESS_KEY` | Khóa của API token |
| `R2_BUCKET` | Tên bucket |
| `R2_PUBLIC_BASE_URL` | Ví dụ `https://files.example.com` |
| `R2_ENDPOINT` | Tùy chọn, chỉ khi endpoint khác `https://<account>.r2.cloudflarestorage.com` (ví dụ bucket jurisdiction EU) |

Chạy bằng `scripts\dev-start.ps1`: ghi các biến vào `config/application.properties` (đã nằm trong `.gitignore`), mỗi dòng `KEY=VALUE`. Chạy Docker: ghi vào `.env`.

## Lưu ý

- URL công khai: ai có link đều xem được, không dùng cho tài liệu riêng tư.
- Sau khi xóa, bản sao trong cache trình duyệt/CDN có thể còn tối đa 1 ngày.
