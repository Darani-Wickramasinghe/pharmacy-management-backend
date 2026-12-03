package com.pharmacy.core.controller;

import com.pharmacy.core.dto.ForgotPasswordRequest;
import com.pharmacy.core.dto.LoginRequest;
import com.pharmacy.core.dto.LoginResponse;
import com.pharmacy.core.dto.ResetPasswordRequest;
import com.pharmacy.core.entity.User;
import com.pharmacy.core.repository.UserRepository;
import com.pharmacy.core.security.JwtService;
import com.pharmacy.core.service.AuditLogService;
import com.pharmacy.core.service.PasswordResetService;
import jakarta.validation.Valid;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final PasswordResetService passwordResetService;
    private final AuditLogService auditLogService;

    public AuthController(
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            UserRepository userRepository,
            PasswordResetService passwordResetService,
            AuditLogService auditLogService) {

        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.userRepository = userRepository;
        this.passwordResetService = passwordResetService;
        this.auditLogService = auditLogService;
    }

    @PostMapping("/login")
    public LoginResponse login(
            @RequestBody @Valid LoginRequest request) {


        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getUsername(),
                        request.getPassword()
                )
        );

        User user =
                userRepository.findByUsername(request.getUsername())
                        .orElseThrow(() ->
                                new BadCredentialsException(
                                        "Invalid username or password"));

        String token =
                jwtService.generateToken(
                        user.getUsername(),
                        user.getUserId()
                );

        auditLogService.log(
                user,
                "LOGIN",
                "User",
                user.getUserId(),
                null);

        return new LoginResponse(
                token,
                user.getUsername(),
                user.getRole().getRoleName()
        );
    }


    @PostMapping("/forgot-password")
    public Map<String, String> forgotPassword(
            @RequestBody @Valid ForgotPasswordRequest request) {

        passwordResetService.requestPasswordReset(request.email());

        return Map.of(
                "message",
                "If an account exists for that email, "
                        + "a password reset link has been sent."
        );
    }

    @PostMapping("/reset-password")
    public Map<String, String> resetPassword(
            @RequestBody @Valid ResetPasswordRequest request) {

        passwordResetService.resetPassword(
                request.token(),
                request.newPassword());

        return Map.of(
                "message",
                "Password reset successfully"
        );
    }
}