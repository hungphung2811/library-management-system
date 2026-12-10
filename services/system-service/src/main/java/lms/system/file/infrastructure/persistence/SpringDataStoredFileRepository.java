package lms.system.file.infrastructure.persistence;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/** Mọi truy vấn là derived query; bộ lọc @TenantId của Hibernate tự thêm điều kiện tenant. */
interface SpringDataStoredFileRepository extends JpaRepository<StoredFileJpaEntity, UUID> {

    Page<StoredFileJpaEntity> findAllByOrderByCreatedAtDescIdDesc(Pageable pageable);
}
