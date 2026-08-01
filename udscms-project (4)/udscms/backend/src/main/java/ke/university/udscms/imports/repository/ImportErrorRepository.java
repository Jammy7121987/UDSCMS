package ke.university.udscms.imports.repository;

import ke.university.udscms.imports.entity.ImportError;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ImportErrorRepository extends JpaRepository<ImportError, UUID> {
    List<ImportError> findByBatchIdOrderByRowNumberAsc(UUID batchId);
}
