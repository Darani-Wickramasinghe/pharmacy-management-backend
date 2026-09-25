package com.pharmacy.core.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

class PasswordEncoderTest {

    private final PasswordEncoder passwordEncoder =
            new PasswordConfig().passwordEncoder();

    @Test
    void generatePasswordHash() {

        String password = "Pharmacist@123";

        String encodedPassword =
                passwordEncoder.encode(password);

        System.out.println("BCrypt hash: " + encodedPassword);
    }
}