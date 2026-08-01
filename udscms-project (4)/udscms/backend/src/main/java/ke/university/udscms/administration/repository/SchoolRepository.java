package ke.university.udscms.administration.repository;

import ke.university.udscms.administration.entity.School;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SchoolRepository extends JpaRepository<School, UUID> {
    Optional<School> findBySchoolCode(String schoolCode);
    boolean existsBySchoolCode(String schoolCode);
    boolean existsBySchoolName(String schoolName);
    List<School> findByDeletedFalseOrderBySchoolNameAsc();

    @Query("SELECT s FROM School s WHERE s.deleted = false AND (:search IS NULL OR " +
           "LOWER(s.schoolName) LIKE LOWER(CONCAT('%', :search, '%')) OR LOWER(s.schoolCode) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<School> search(@Param("search") String search, Pageable pageable);
}
