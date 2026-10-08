package com.pharmacy.core.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {

    private final CustomUserDetailsService customUserDetailsService;
    private final PasswordEncoder passwordEncoder;
    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(
            CustomUserDetailsService customUserDetailsService,
            PasswordEncoder passwordEncoder,
            JwtAuthenticationFilter jwtAuthenticationFilter) {

        this.customUserDetailsService = customUserDetailsService;
        this.passwordEncoder = passwordEncoder;
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }
    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration configuration)
            throws Exception {

        return configuration.getAuthenticationManager();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {

        DaoAuthenticationProvider provider =
                new DaoAuthenticationProvider(customUserDetailsService);

        provider.setPasswordEncoder(passwordEncoder);

        return provider;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )
                .userDetailsService(customUserDetailsService)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/**").permitAll()
                        .requestMatchers("/api/users/**")
                        .hasRole("ADMIN")

                        .requestMatchers("/api/roles/**")
                        .hasRole("ADMIN")

                        .requestMatchers("/api/medicines/**")
                        .hasAnyRole("ADMIN", "PHARMACIST")

                        .requestMatchers("/api/medicine-categories/**")
                        .hasAnyRole("ADMIN", "PHARMACIST")

                        .requestMatchers("/api/suppliers/**")
                        .hasAnyRole("ADMIN", "PHARMACIST")

                        .requestMatchers("/api/medicine-batches/**")
                        .hasAnyRole("ADMIN", "PHARMACIST")

                        .requestMatchers("/api/purchase-orders/**")
                        .hasAnyRole("ADMIN", "PHARMACIST")

                        .requestMatchers("/api/purchase-order-items/**")
                        .hasAnyRole("ADMIN", "PHARMACIST")

                        .requestMatchers("/api/grns/**")
                        .hasAnyRole("ADMIN", "PHARMACIST")

                        .requestMatchers("/api/grn-items/**")
                        .hasAnyRole("ADMIN", "PHARMACIST")

                        .requestMatchers("/api/stock-transactions/**")
                        .hasAnyRole("ADMIN", "PHARMACIST")

                        .requestMatchers("/api/reports/**")
                        .hasRole("ADMIN")

                        // ADMIN + PHARMACIST + CASHIER
                        .requestMatchers("/api/sales/**")
                        .hasAnyRole("ADMIN", "PHARMACIST", "CASHIER")

                        // ADMIN + CASHIER
                        .requestMatchers("/api/payments/**")
                        .hasAnyRole("ADMIN", "CASHIER")

                        .requestMatchers("/api/audit-logs/**")
                        .hasRole("ADMIN")

                        .anyRequest().authenticated()
                )
        .addFilterBefore(
                jwtAuthenticationFilter,
                UsernamePasswordAuthenticationFilter.class
        );

        return http.build();
    }
}