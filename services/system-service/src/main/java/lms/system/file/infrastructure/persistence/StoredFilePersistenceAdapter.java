package lms.system.file.infrastructure.persistence;

import java.util.Optional;
import java.util.UUID;
import lms.system.file.application.FileRepositoryPort;
import lms.system.file.domain.StoredFile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

@Repository
class StoredFilePersistenceAdapter implements FileRepositoryPort {

    private final SpringDataStoredFileRepository jpa;

    StoredFilePersistenceAdapter(SpringDataStoredFileRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public StoredFile save(StoredFile file) {
        return jpa.saveAndFlush(StoredFileJpaEntity.from(file)).toDomain();
    }

    @Override
    public Optional<StoredFile> findById(UUID id) {
        return jpa.findById(id).map(StoredFileJpaEntity::toDomain);
    }

    @Override
    public FilePage findPage(int page, int size) {
        Page<StoredFileJpaEntity> found = jpa.findAllByOrderByCreatedAtDescIdDesc(PageRequest.of(page, size));
        return new FilePage(found.stream().map(StoredFileJpaEntity::toDomain).toList(), page, size,
                found.getTotalElements());
    }

    @Override
    public void deleteById(UUID id) {
        jpa.findById(id).ifPresent(jpa::delete);
    }
}
