package com.pharmacy.core.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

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
    public CorsConfigurationSource corsConfigurationSource(
            @Value("${cors.allowed-origins:http://localhost:3000,http://localhost:5173,http://localhost:4200}")
            String allowedOrigins) {

        CorsConfiguration configuration = new CorsConfiguration();

        configuration.setAllowedOrigins(
                Arrays.stream(allowedOrigins.split(","))
                        .map(String::trim)
                        .filter(origin -> !origin.isEmpty())
                        .toList());

        configuration.setAllowedMethods(List.of(
                "GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));

        configuration.setAllowedHeaders(List.of(
                "Authorization", "Content-Type"));

        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration("/**", configuration);

        return source;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http
                .cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )
                .userDetailsService(customUserDetailsService)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/**").permitAll()


                        .requestMatchers("/api/supplier-portal/**")
                        .hasRole("SUPPLIER")

                        .requestMatchers(HttpMethod.PUT,
                                "/api/suppliers/*/user/*")
                        .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE,
                                "/api/suppliers/*/user")
                        .hasRole("ADMIN")

                        .requestMatchers(HttpMethod.GET,
                                "/api/medicines/pos-search")
                        .hasAnyRole("ADMIN", "PHARMACIST", "CASHIER")

                        .requestMatchers("/api/sales/report/**")
                        .hasRole("ADMIN")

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

                        .requestMatchers("/api/sales/**")
                        .hasAnyRole("ADMIN", "PHARMACIST", "CASHIER")

                        .requestMatchers("/api/sale-items/**")
                        .hasAnyRole("ADMIN", "PHARMACIST", "CASHIER")

                        .requestMatchers("/api/payments/**")
                        .hasAnyRole("ADMIN", "CASHIER")

                        .requestMatchers("/api/audit-logs/**")
                        .hasRole("ADMIN")

                        .anyRequest()
                        .hasAnyRole("ADMIN", "PHARMACIST", "CASHIER")
                )
                .addFilterBefore(
                        jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class
                );

        return http.build();
    }
}