package ke.university.udscms.imports.repository;

import ke.university.udscms.imports.entity.ImportBatch;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ImportBatchRepository extends JpaRepository<ImportBatch, UUID> {
    Page<ImportBatch> findByBatchTypeOrderByImportedDateDesc(String batchType, Pageable pageable);
}
