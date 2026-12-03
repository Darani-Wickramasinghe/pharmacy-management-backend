package com.pharmacy.core.repository;

import com.pharmacy.core.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByUsername(String username);

    Optional<User> findByEmail(String email);

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    boolean existsByEmailIgnoreCase(String email);

    @Query("""
    SELECT u FROM User u
    JOIN u.role r
    WHERE LOWER(r.roleName) IN :roleNames
    AND LOWER(u.status) = LOWER(:status)
    """)
    List<User> findActiveNotificationRecipients(
            @Param("roleNames") List<String> roleNames,
            @Param("status") String status
    );
}