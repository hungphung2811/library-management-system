package lms.system.file.domain;

/** Nơi giữ nội dung file. Lưu theo từng file để đổi nơi upload không làm mất file cũ. */
public enum StorageBackend {
    /** Cloudflare R2. */
    R2,
    /** Bảng stored_file_contents của system_db: dự phòng khi chưa có R2. */
    DATABASE
}
