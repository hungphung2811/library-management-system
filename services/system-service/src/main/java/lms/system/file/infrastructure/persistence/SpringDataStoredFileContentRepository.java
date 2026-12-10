package lms.system.file.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

/** Bộ lọc @TenantId và RLS giới hạn theo tenant đang bind. */
interface SpringDataStoredFileContentRepository extends JpaRepository<StoredFileContentJpaEntity, String> {
}
