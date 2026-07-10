package ke.university.udscms.authentication.repository;

import ke.university.udscms.authentication.entity.Permission;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface PermissionRepository extends JpaRepository<Permission, UUID> {
}
