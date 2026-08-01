package ke.university.udscms.clearance.repository;

import ke.university.udscms.clearance.entity.ClearanceRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

public interface ClearanceRequestRepository extends JpaRepository<ClearanceRequest, UUID> {

    Optional<ClearanceRequest> findByStudent_StudentIdAndCohort_CohortIdAndStatus(
            UUID studentId, UUID cohortId, String status);

    boolean existsByStudent_StudentIdAndCohort_CohortIdAndStatus(UUID studentId, UUID cohortId, String status);

    @Query("SELECT cr FROM ClearanceRequest cr WHERE cr.student.studentId = :studentId ORDER BY cr.requestDate DESC")
    Page<ClearanceRequest> findByStudent(@Param("studentId") UUID studentId, Pageable pageable);

    Page<ClearanceRequest> findByCurrentStateOrderByRequestDateAsc(String currentState, Pageable pageable);

    long countByStatus(String status);

    @Query(value = "SELECT cr FROM ClearanceRequest cr JOIN FETCH cr.student s JOIN FETCH cr.cohort c WHERE " +
           "(:status IS NULL OR cr.status = :status) AND " +
           "(:cohortId IS NULL OR c.cohortId = :cohortId) AND " +
           "(:startDate IS NULL OR cr.requestDate >= :startDate) AND " +
           "(:endDate IS NULL OR cr.requestDate <= :endDate)",
           countQuery = "SELECT COUNT(cr) FROM ClearanceRequest cr WHERE " +
           "(:status IS NULL OR cr.status = :status) AND " +
           "(:cohortId IS NULL OR cr.cohort.cohortId = :cohortId) AND " +
           "(:startDate IS NULL OR cr.requestDate >= :startDate) AND " +
           "(:endDate IS NULL OR cr.requestDate <= :endDate)")
    Page<ClearanceRequest> search(@Param("status") String status,
                                   @Param("cohortId") UUID cohortId,
                                   @Param("startDate") LocalDateTime startDate,
                                   @Param("endDate") LocalDateTime endDate,
                                   Pageable pageable);
}
