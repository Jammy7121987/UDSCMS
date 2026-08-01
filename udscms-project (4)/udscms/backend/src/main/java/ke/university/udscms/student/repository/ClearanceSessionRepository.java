package ke.university.udscms.student.repository;

import ke.university.udscms.student.entity.ClearanceSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ClearanceSessionRepository extends JpaRepository<ClearanceSession, UUID> {
    Optional<ClearanceSession> findFirstByCohort_CohortIdAndStatus(UUID cohortId, String status);
}
