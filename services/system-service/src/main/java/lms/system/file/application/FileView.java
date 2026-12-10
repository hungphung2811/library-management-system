package lms.system.file.application;

import lms.system.file.domain.StoredFile;

/** File kèm URL công khai (ghép lúc đọc, đổi tên miền không phải sửa dữ liệu). */
public record FileView(StoredFile file, String url) {
}
