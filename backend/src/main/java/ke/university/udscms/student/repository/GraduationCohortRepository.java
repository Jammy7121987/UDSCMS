package ke.university.udscms.student.repository;

import ke.university.udscms.student.entity.GraduationCohort;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface GraduationCohortRepository extends JpaRepository<GraduationCohort, UUID> {
}
