package com.pharmacy.core.controller;

import com.pharmacy.core.dto.ForgotPasswordRequest;
import com.pharmacy.core.dto.LoginRequest;
import com.pharmacy.core.dto.LoginResponse;
import com.pharmacy.core.dto.ResetPasswordRequest;
import com.pharmacy.core.security.JwtService;
import com.pharmacy.core.service.PasswordResetService;
import com.pharmacy.core.entity.User;
import com.pharmacy.core.repository.UserRepository;
import jakarta.validation.Valid;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final PasswordResetService passwordResetService;

    public AuthController(
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            UserRepository userRepository,
            PasswordResetService passwordResetService) {

        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.userRepository = userRepository;
        this.passwordResetService = passwordResetService;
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
                                new RuntimeException("User not found"));

        String token =
                jwtService.generateToken(
                        user.getUsername(),
                        user.getUserId()
                );


        return new LoginResponse(
                token,
                user.getUsername(),
                user.getRole().getRoleName()
        );
    }

    @PostMapping("/forgot-password")
    public Map<String, String> forgotPassword(
            @RequestBody @Valid ForgotPasswordRequest request) {

        String resetToken =
                passwordResetService.createResetToken(
                        request.email());

        return Map.of(
                "message",
                "Password reset token generated",
                "resetToken",
                resetToken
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