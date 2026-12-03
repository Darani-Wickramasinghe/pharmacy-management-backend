package com.pharmacy.core.repository;

import com.pharmacy.core.entity.PasswordResetToken;
import com.pharmacy.core.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PasswordResetTokenRepository
        extends JpaRepository<PasswordResetToken, UUID> {

    Optional<PasswordResetToken> findByTokenHash(String tokenHash);

    Optional<PasswordResetToken> findFirstByUserOrderByCreatedAtDesc(
            User user);

    void deleteByUser(User user);
}