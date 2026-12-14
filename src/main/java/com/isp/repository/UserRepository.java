
package com.isp.repository;

import com.isp.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.List;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    List<User> findAllByRoleAndActiveTrueOrderByFullNameAscIdAsc(String role);

    List<User> findAllByRoleOrderByFullNameAscIdAsc(String role);

    List<User> findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCase(
            String fullName, String email);

    long countByRole(String role);
}
