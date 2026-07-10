package ke.university.udscms.workflow.repository;

import ke.university.udscms.workflow.entity.WorkflowTask;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface WorkflowTaskRepository extends JpaRepository<WorkflowTask, UUID> {

    List<WorkflowTask> findByInstance_InstanceId(UUID instanceId);

    @Query("SELECT t FROM WorkflowTask t WHERE t.instance.instanceId = :instanceId AND t.status = :status")
    List<WorkflowTask> findByInstanceAndStatus(@Param("instanceId") UUID instanceId, @Param("status") String status);

    @Query("SELECT t FROM WorkflowTask t WHERE t.step.department.departmentId = :departmentId AND t.status = 'PENDING'")
    Page<WorkflowTask> findPendingByDepartment(@Param("departmentId") UUID departmentId, Pageable pageable);

    @Query("SELECT t FROM WorkflowTask t WHERE t.assignedUserId = :userId AND t.status = 'PENDING'")
    Page<WorkflowTask> findPendingByAssignedUser(@Param("userId") UUID userId, Pageable pageable);

    long countByStep_Department_DepartmentIdAndStatus(UUID departmentId, String status);

    long countByStatus(String status);

    @Query("SELECT t.step.department.departmentId as deptId, t.step.department.departmentName as deptName, " +
           "t.status as status, COUNT(t) as cnt FROM WorkflowTask t GROUP BY t.step.department.departmentId, t.step.department.departmentName, t.status")
    List<Object[]> countGroupedByDepartmentAndStatus();
}
