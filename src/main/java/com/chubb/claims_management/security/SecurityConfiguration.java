package com.chubb.claims_management.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.http.HttpMethod;

@Configuration
public class SecurityConfiguration {
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService userDetailsService(
            PasswordEncoder passwordEncoder,
            @Value("${CLAIMANT_USERNAME:claimant@example.com}") String claimantUsername,
            @Value("${CLAIMANT_PASSWORD}") String claimantPassword,
            @Value("${OFFICER_USERNAME:officer@example.com}") String officerUsername,
            @Value("${OFFICER_PASSWORD}") String officerPassword,
            @Value("${MANAGER_USERNAME:manager@example.com}") String managerUsername,
            @Value("${MANAGER_PASSWORD}") String managerPassword) {
        return new InMemoryUserDetailsManager(
                user(claimantUsername, claimantPassword, "CLAIMANT", passwordEncoder),
                user(officerUsername, officerPassword, "CLAIMS_OFFICER", passwordEncoder),
                user(managerUsername, managerPassword, "CLAIMS_MANAGER", passwordEncoder)
        );
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/actuator/health/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/claims").hasRole("CLAIMANT")
                        .requestMatchers(HttpMethod.POST, "/api/v1/claims/*/information").hasRole("CLAIMANT")
                        .requestMatchers(HttpMethod.POST, "/api/v1/claims/*/pickup").hasRole("CLAIMS_OFFICER")
                        .requestMatchers(HttpMethod.POST, "/api/v1/claims/*/assignment").hasRole("CLAIMS_MANAGER")
                        .requestMatchers(HttpMethod.POST,
                                "/api/v1/claims/*/review",
                                "/api/v1/claims/*/information-requests",
                                "/api/v1/claims/*/decisions",
                                "/api/v1/claims/*/settlement")
                        .hasAnyRole("CLAIMS_OFFICER", "CLAIMS_MANAGER")
                        .requestMatchers(HttpMethod.GET, "/api/v1/claims")
                        .hasAnyRole("CLAIMS_OFFICER", "CLAIMS_MANAGER")
                        .requestMatchers(HttpMethod.GET,
                                "/api/v1/claims/*",
                                "/api/v1/claims/*/activities")
                        .hasAnyRole("CLAIMANT", "CLAIMS_OFFICER", "CLAIMS_MANAGER")
                        .requestMatchers(HttpMethod.GET, "/api/v1/workload")
                        .hasAnyRole("CLAIMS_OFFICER", "CLAIMS_MANAGER")
                        .anyRequest().denyAll())
                .httpBasic(Customizer.withDefaults())
                .build();
    }

    private UserDetails user(String username, String password, String role, PasswordEncoder passwordEncoder) {
        if (password.isBlank()) {
            throw new IllegalStateException("A non-empty password must be configured for " + role);
        }
        return User.withUsername(username)
                .password(passwordEncoder.encode(password))
                .roles(role)
                .build();
    }
}
