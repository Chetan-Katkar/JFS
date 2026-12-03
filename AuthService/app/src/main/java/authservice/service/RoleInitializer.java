package authservice.service;

import authservice.entities.UserRoles;
import authservice.repository.UserRoleRepository;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RoleInitializer {

    @Bean
    ApplicationRunner initializeDefaultRole(UserRoleRepository userRoleRepository) {
        return arguments -> ensureDefaultRole(userRoleRepository);
    }

    void ensureDefaultRole(UserRoleRepository userRoleRepository) {
        userRoleRepository.findByNameIgnoreCase("ROLE_USER")
                .orElseGet(() -> userRoleRepository.save(new UserRoles("ROLE_USER")));
    }
}
