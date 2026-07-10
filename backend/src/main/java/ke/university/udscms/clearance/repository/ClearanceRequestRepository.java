package ke.university.udscms.clearance.repository;

import ke.university.udscms.clearance.entity.ClearanceRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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
}
