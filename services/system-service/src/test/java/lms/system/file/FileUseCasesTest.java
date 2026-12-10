package lms.system.file;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lms.system.file.application.DeleteFileUseCase;
import lms.system.file.application.FileRepositoryPort;
import lms.system.file.application.FileStorages;
import lms.system.file.application.FileView;
import lms.system.file.application.ObjectStoragePort;
import lms.system.file.application.QueryFilesUseCase;
import lms.system.file.application.UploadFileUseCase;
import lms.system.file.domain.FileErrorCode;
import lms.system.file.domain.FileException;
import lms.system.file.domain.FileType;
import lms.system.file.domain.StorageBackend;
import lms.system.file.domain.StoredFile;
import org.junit.jupiter.api.Test;

class FileUseCasesTest {

    private static final UUID TENANT = UUID.fromString("00000000-0000-0000-0000-0000000000d1");
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3};

    private final FakeStorage database = new FakeStorage(StorageBackend.DATABASE, "/api/files/content/");
    private final FakeStorage r2 = new FakeStorage(StorageBackend.R2, "https://files.test/");
    private final FakeRepository repository = new FakeRepository();
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-05T00:00:00Z"), ZoneOffset.UTC);

    private final FileStorages toDatabase = new FileStorages(database, List.of(r2, database));
    private final UploadFileUseCase upload = new UploadFileUseCase(repository, toDatabase, clock, 1024);
    private final DeleteFileUseCase delete = new DeleteFileUseCase(repository, toDatabase);

    @Test
    void nhanDangLoaiTheoNoiDung() {
        assertThat(FileType.detect(PNG)).contains(FileType.PNG);
        assertThat(FileType.detect(new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0})).contains(FileType.JPEG);
        assertThat(FileType.detect(ascii("GIF89a.."))).contains(FileType.GIF);
        assertThat(FileType.detect(ascii("RIFF0000WEBPVP8 "))).contains(FileType.WEBP);
        assertThat(FileType.detect(ascii("%PDF-1.7"))).contains(FileType.PDF);
        assertThat(FileType.detect(ascii("RIFF0000WAVE"))).isEmpty();
        assertThat(FileType.detect(ascii("<svg onload=alert(1)>"))).isEmpty();
        assertThat(FileType.detect(ascii("<html>"))).isEmpty();
        assertThat(FileType.detect(new byte[] {(byte) 0x89})).isEmpty();
        assertThat(FileType.fromExtension("png")).contains(FileType.PNG);
        assertThat(FileType.fromExtension("svg")).isEmpty();
    }

    @Test
    void uploadSinhKhoaTheoTenantVaGhiNoiLuu() {
        FileView view = upload.execute(TENANT, null, "C:\\anh\\../bìa sách\n.exe", PNG);

        StoredFile file = view.file();
        assertThat(file.objectKey()).isEqualTo("tenants/" + TENANT + "/" + file.id() + ".png");
        assertThat(file.originalName()).isEqualTo("bìa sách.exe");
        assertThat(file.contentType()).isEqualTo("image/png");
        assertThat(file.sizeBytes()).isEqualTo(PNG.length);
        assertThat(file.storage()).isEqualTo(StorageBackend.DATABASE);
        assertThat(view.url()).isEqualTo("/api/files/content/" + file.objectKey());
        assertThat(database.objects).containsOnlyKeys(file.objectKey());
        assertThat(r2.objects).isEmpty();
    }

    @Test
    void doiNoiUploadThiFileCuVanDocVaXoaTheoNoiLuuCuaNo() {
        StoredFile old = upload.execute(TENANT, null, "cu.png", PNG).file();
        FileStorages toR2 = new FileStorages(r2, List.of(r2, database));

        StoredFile fresh = new UploadFileUseCase(repository, toR2, clock, 1024).execute(TENANT, null, "moi.png", PNG)
                .file();
        QueryFilesUseCase query = new QueryFilesUseCase(repository, toR2);

        assertThat(fresh.storage()).isEqualTo(StorageBackend.R2);
        assertThat(query.get(old.id()).url()).startsWith("/api/files/content/");
        assertThat(query.get(fresh.id()).url()).startsWith("https://files.test/");
        new DeleteFileUseCase(repository, toR2).execute(old.id());
        assertThat(database.objects).isEmpty();
        assertThat(r2.objects).containsOnlyKeys(fresh.objectKey());
    }

    @Test
    void tenTrongHoacQuaDaiDuocChuanHoa() {
        assertThat(upload.execute(TENANT, null, null, PNG).file().originalName()).isEqualTo("file.png");
        assertThat(upload.execute(TENANT, null, "a".repeat(400), PNG).file().originalName()).hasSize(255);
    }

    @Test
    void tuChoiFileRongQuaLonHoacSaiLoaiMaKhongLuu() {
        assertCode(() -> upload.execute(TENANT, null, "a.png", new byte[0]), FileErrorCode.FILE_EMPTY);
        assertCode(() -> upload.execute(TENANT, null, "a.png", null), FileErrorCode.FILE_EMPTY);
        assertCode(() -> upload.execute(TENANT, null, "a.png", new byte[1025]), FileErrorCode.FILE_TOO_LARGE);
        assertCode(() -> upload.execute(TENANT, null, "a.png", ascii("<script>")), FileErrorCode.FILE_TYPE_NOT_ALLOWED);
        assertThat(database.objects).isEmpty();
    }

    @Test
    void ghiMetadataLoiThiXoaNoiDungVuaLuu() {
        repository.failOnSave = true;

        assertThatThrownBy(() -> upload.execute(TENANT, null, "a.png", PNG)).hasMessage("db down");
        assertThat(database.objects).isEmpty();
    }

    @Test
    void noiLuuLoiKhiXoaThiGiuMetadataDeXoaLai() {
        UUID id = upload.execute(TENANT, null, "a.png", PNG).file().id();
        database.failOnDelete = true;

        assertCode(() -> delete.execute(id), FileErrorCode.STORAGE_UNAVAILABLE);
        assertThat(repository.rows).containsKey(id);

        database.failOnDelete = false;
        delete.execute(id);
        assertThat(repository.rows).isEmpty();
        assertThat(database.objects).isEmpty();
        assertCode(() -> delete.execute(id), FileErrorCode.FILE_NOT_FOUND);
    }

    @Test
    void noiLuuKhongDangKyThiBaoChuaCauHinh() {
        FileStorages onlyDatabase = new FileStorages(database, List.of());

        assertCode(() -> onlyDatabase.of(StorageBackend.R2), FileErrorCode.STORAGE_NOT_CONFIGURED);
    }

    private static byte[] ascii(String s) {
        return s.getBytes(StandardCharsets.US_ASCII);
    }

    private static void assertCode(Runnable call, FileErrorCode code) {
        assertThatThrownBy(call::run).isInstanceOfSatisfying(FileException.class,
                e -> assertThat(e.code()).isEqualTo(code));
    }

    private static final class FakeStorage implements ObjectStoragePort {
        final Map<String, byte[]> objects = new LinkedHashMap<>();
        final StorageBackend backend;
        final String base;
        boolean failOnDelete;

        FakeStorage(StorageBackend backend, String base) {
            this.backend = backend;
            this.base = base;
        }

        @Override
        public StorageBackend backend() {
            return backend;
        }

        @Override
        public void put(String key, byte[] content, String contentType) {
            objects.put(key, content);
        }

        @Override
        public void delete(String key) {
            if (failOnDelete) {
                throw new FileException(FileErrorCode.STORAGE_UNAVAILABLE, "x");
            }
            objects.remove(key);
        }

        @Override
        public String publicUrl(String key) {
            return base + key;
        }
    }

    private static final class FakeRepository implements FileRepositoryPort {
        final Map<UUID, StoredFile> rows = new LinkedHashMap<>();
        boolean failOnSave;

        @Override
        public StoredFile save(StoredFile file) {
            if (failOnSave) {
                throw new IllegalStateException("db down");
            }
            rows.put(file.id(), file);
            return file;
        }

        @Override
        public Optional<StoredFile> findById(UUID id) {
            return Optional.ofNullable(rows.get(id));
        }

        @Override
        public FilePage findPage(int page, int size) {
            List<StoredFile> all = new ArrayList<>(rows.values());
            return new FilePage(all, page, size, all.size());
        }

        @Override
        public void deleteById(UUID id) {
            rows.remove(id);
        }
    }
}
