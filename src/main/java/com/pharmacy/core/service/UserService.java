package com.pharmacy.core.service;

import com.pharmacy.core.dto.UserUpdateRequest;
import com.pharmacy.core.entity.Role;
import com.pharmacy.core.entity.User;
import com.pharmacy.core.exception.ResourceNotFoundException;
import com.pharmacy.core.repository.RoleRepository;
import com.pharmacy.core.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class UserService {

    private static final int MIN_PASSWORD_LENGTH = 8;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final RoleRepository roleRepository;
    private final CurrentUserService currentUserService;

    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            RoleRepository roleRepository,
            CurrentUserService currentUserService) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.roleRepository = roleRepository;
        this.currentUserService = currentUserService;
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    public User getUserById(UUID id) {
        return userRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));
    }

    public User createUser(User user) {

        if (userRepository.existsByUsername(user.getUsername())) {
            throw new IllegalArgumentException("Username already exists");
        }

        if (user.getEmail() != null) {
            user.setEmail(user.getEmail().trim().toLowerCase());

            if (userRepository.existsByEmailIgnoreCase(user.getEmail())) {
                throw new IllegalArgumentException("Email already exists");
            }
        }

        String rawPassword = user.getPasswordHash();

        if (rawPassword == null
                || rawPassword.length() < MIN_PASSWORD_LENGTH) {

            throw new IllegalArgumentException(
                    "Password must be at least "
                            + MIN_PASSWORD_LENGTH + " characters");
        }

        if (user.getRole() == null || user.getRole().getRoleId() == null) {
            throw new IllegalArgumentException("Role is required");
        }

        Role role = roleRepository.findById(user.getRole().getRoleId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Role not found"));

        user.setUserId(null);
        user.setRole(role);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());

        return userRepository.save(user);
    }

    public User updateUser(UUID id, UserUpdateRequest updatedUser) {

        User existingUser = userRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        String newEmail = updatedUser.getEmail() == null
                ? null
                : updatedUser.getEmail().trim().toLowerCase();

        if (newEmail != null
                && !newEmail.equalsIgnoreCase(existingUser.getEmail())
                && userRepository.existsByEmailIgnoreCase(newEmail)) {

            throw new IllegalArgumentException("Email already exists");
        }

        existingUser.setFirstName(updatedUser.getFirstName());
        existingUser.setLastName(updatedUser.getLastName());
        existingUser.setEmail(newEmail);
        existingUser.setPhone(updatedUser.getPhone());
        existingUser.setStatus(updatedUser.getStatus());

        if (updatedUser.getRoleId() != null) {
            Role role = roleRepository.findById(updatedUser.getRoleId())
                    .orElseThrow(() ->
                            new ResourceNotFoundException("Role not found"));

            existingUser.setRole(role);
        }

        existingUser.setUpdatedAt(LocalDateTime.now());

        return userRepository.save(existingUser);
    }

    public void deleteUser(UUID id) {

        User user = userRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        if (user.getUserId().equals(
                currentUserService.getCurrentUserId())) {

            throw new IllegalArgumentException(
                    "You cannot deactivate your own account");
        }

        user.setStatus("INACTIVE");
        user.setUpdatedAt(LocalDateTime.now());

        userRepository.save(user);
    }
}