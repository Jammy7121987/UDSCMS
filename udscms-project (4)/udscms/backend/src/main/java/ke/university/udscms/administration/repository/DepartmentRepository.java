package ke.university.udscms.administration.repository;

import ke.university.udscms.administration.entity.Department;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface DepartmentRepository extends JpaRepository<Department, UUID> {
    Optional<Department> findByDepartmentCode(String departmentCode);
    boolean existsByDepartmentCode(String departmentCode);

    /** Used only by School deletion (SCR-013) to block deleting a school that still has departments. */
    boolean existsBySchool_SchoolIdAndDeletedFalse(UUID schoolId);

    @Query("SELECT d FROM Department d WHERE d.deleted = false AND " +
           "(:schoolId IS NULL OR d.school.schoolId = :schoolId) AND (:search IS NULL OR " +
           "LOWER(d.departmentName) LIKE LOWER(CONCAT('%', :search, '%')) OR LOWER(d.departmentCode) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Department> search(@Param("search") String search, @Param("schoolId") UUID schoolId, Pageable pageable);
}
