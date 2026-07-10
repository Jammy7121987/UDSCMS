package ke.university.udscms.administration.repository;

import ke.university.udscms.administration.entity.Programme;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ProgrammeRepository extends JpaRepository<Programme, UUID> {
    Optional<Programme> findByProgrammeCode(String programmeCode);
    boolean existsByProgrammeCode(String programmeCode);
}
