package com.pharmacy.core.service;

import com.pharmacy.core.entity.PasswordResetToken;
import com.pharmacy.core.entity.User;
import com.pharmacy.core.repository.PasswordResetTokenRepository;
import com.pharmacy.core.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Optional;

@Service
public class PasswordResetService {

    private static final int TOKEN_EXPIRY_MINUTES = 15;
    private static final int MIN_SECONDS_BETWEEN_REQUESTS = 60;

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final AuditLogService auditLogService;
    private final SecureRandom secureRandom = new SecureRandom();

    @Value("${app.frontend.reset-password-url:http://localhost:3000/reset-password}")
    private String resetPasswordUrl;

    public PasswordResetService(
            UserRepository userRepository,
            PasswordResetTokenRepository passwordResetTokenRepository,
            PasswordEncoder passwordEncoder,
            EmailService emailService,
            AuditLogService auditLogService) {

        this.userRepository = userRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public void requestPasswordReset(String email) {

        if (email == null || email.isBlank()) {
            return;
        }

        Optional<User> optionalUser =
                userRepository.findByEmailIgnoreCase(email.trim());

        if (optionalUser.isEmpty()) {
            return;
        }

        User user = optionalUser.get();

        if (!"ACTIVE".equalsIgnoreCase(user.getStatus())) {
            return;
        }

        Optional<PasswordResetToken> latest =
                passwordResetTokenRepository
                        .findFirstByUserOrderByCreatedAtDesc(user);

        if (latest.isPresent()
                && latest.get().getCreatedAt().isAfter(
                LocalDateTime.now()
                        .minusSeconds(MIN_SECONDS_BETWEEN_REQUESTS))) {
            return;
        }

        passwordResetTokenRepository.deleteByUser(user);

        byte[] tokenBytes = new byte[32];
        secureRandom.nextBytes(tokenBytes);

        String rawToken =
                Base64.getUrlEncoder()
                        .withoutPadding()
                        .encodeToString(tokenBytes);

        PasswordResetToken resetToken = new PasswordResetToken();
        resetToken.setUser(user);
        resetToken.setTokenHash(hashToken(rawToken));
        resetToken.setExpiresAt(
                LocalDateTime.now().plusMinutes(TOKEN_EXPIRY_MINUTES));
        resetToken.setUsed(false);
        resetToken.setCreatedAt(LocalDateTime.now());

        passwordResetTokenRepository.save(resetToken);

        String link = resetPasswordUrl
                + (resetPasswordUrl.contains("?") ? "&" : "?")
                + "token="
                + URLEncoder.encode(rawToken, StandardCharsets.UTF_8);

        emailService.sendPasswordResetEmail(
                user.getEmail(),
                user.getFirstName(),
                link,
                TOKEN_EXPIRY_MINUTES);

        auditLogService.log(
                user,
                "PASSWORD_RESET_REQUESTED",
                "User",
                user.getUserId(),
                null);
    }

    @Transactional
    public void resetPassword(
            String rawToken,
            String newPassword) {

        String tokenHash = hashToken(rawToken);

        PasswordResetToken resetToken =
                passwordResetTokenRepository
                        .findByTokenHash(tokenHash)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Invalid or expired password reset token"));

        if (resetToken.isUsed()
                || resetToken.getExpiresAt()
                .isBefore(LocalDateTime.now())) {

            throw new IllegalArgumentException(
                    "Invalid or expired password reset token");
        }

        User user = resetToken.getUser();

        if (!"ACTIVE".equalsIgnoreCase(user.getStatus())) {
            throw new IllegalArgumentException(
                    "Invalid or expired password reset token");
        }

        user.setPasswordHash(
                passwordEncoder.encode(newPassword));

        user.setUpdatedAt(LocalDateTime.now());

        userRepository.save(user);

        passwordResetTokenRepository.deleteByUser(user);

        auditLogService.log(
                user,
                "PASSWORD_RESET_COMPLETED",
                "User",
                user.getUserId(),
                null);
    }

    private String hashToken(String token) {

        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash =
                    digest.digest(
                            token.getBytes(StandardCharsets.UTF_8));

            StringBuilder hexString = new StringBuilder();

            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);

                if (hex.length() == 1) {
                    hexString.append('0');
                }

                hexString.append(hex);
            }

            return hexString.toString();

        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(
                    "SHA-256 algorithm not available", e);
        }
    }
}