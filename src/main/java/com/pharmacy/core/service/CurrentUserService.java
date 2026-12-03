package com.pharmacy.core.service;

import com.pharmacy.core.entity.User;
import com.pharmacy.core.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class CurrentUserService {

    private final UserRepository userRepository;

    public CurrentUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User getCurrentUser() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {

            throw new AccessDeniedException("Authentication required");
        }

        return userRepository.findByUsername(authentication.getName())
                .orElseThrow(() ->
                        new AccessDeniedException("User not found"));
    }

    public UUID getCurrentUserId() {
        return getCurrentUser().getUserId();
    }

    public boolean hasRole(User user, String roleName) {
        return user.getRole() != null
                && roleName.equalsIgnoreCase(
                user.getRole().getRoleName());
    }
}