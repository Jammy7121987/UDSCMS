package ke.university.udscms.workflow.repository;

import ke.university.udscms.workflow.entity.Approval;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ApprovalRepository extends JpaRepository<Approval, UUID> {
    Optional<Approval> findByTaskId(UUID taskId);
}
