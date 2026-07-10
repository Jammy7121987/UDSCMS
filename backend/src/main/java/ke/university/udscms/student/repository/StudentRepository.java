package ke.university.udscms.student.repository;

import ke.university.udscms.student.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface StudentRepository extends JpaRepository<Student, UUID> {
    Optional<Student> findByRegistrationNumberAndDeletedFalse(String registrationNumber);
    Optional<Student> findByUserId(UUID userId);
    boolean existsByRegistrationNumber(String registrationNumber);
}
