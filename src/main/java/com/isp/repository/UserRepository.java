
package com.isp.repository;

import com.isp.entity.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Collection;
import java.util.Optional;
import java.util.List;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    List<User> findAllByRoleInAndActiveTrue(Collection<String> roles);

    List<User> findAllByRoleAndActiveTrueOrderByFullNameAscIdAsc(String role);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select account from User account where account.id = :id")
    Optional<User> findByIdForAssignment(@Param("id") Long id);

    List<User> findAllByRoleOrderByFullNameAscIdAsc(String role);

    List<User> findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCase(
            String fullName, String email);

    long countByRole(String role);
}
