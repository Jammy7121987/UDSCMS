package ke.university.udscms.administration.repository;

import ke.university.udscms.administration.entity.Programme;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface ProgrammeRepository extends JpaRepository<Programme, UUID> {
    Optional<Programme> findByProgrammeCode(String programmeCode);
    boolean existsByProgrammeCode(String programmeCode);

    @Query("SELECT p FROM Programme p WHERE p.deleted = false AND " +
           "(:departmentId IS NULL OR p.department.departmentId = :departmentId) AND (:search IS NULL OR " +
           "LOWER(p.programmeName) LIKE LOWER(CONCAT('%', :search, '%')) OR LOWER(p.programmeCode) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Programme> search(@Param("search") String search, @Param("departmentId") UUID departmentId, Pageable pageable);
}
