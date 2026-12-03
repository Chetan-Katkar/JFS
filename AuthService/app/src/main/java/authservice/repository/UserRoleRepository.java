package authservice.repository;

import authservice.entities.UserRoles;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRoleRepository extends JpaRepository<UserRoles, Long> {

    Optional<UserRoles> findByNameIgnoreCase(String name);
}
