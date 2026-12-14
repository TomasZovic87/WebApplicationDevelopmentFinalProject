package com.zovic.clublocker.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.session.HttpSessionEventPublisher;

@Configuration
@EnableMethodSecurity   // enables @PreAuthorize (used on the admin controller)
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Tracks who is logged in, so an admin can sign a user out when their account changes. */
    @Bean
    public SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    /** Tells the session registry when HTTP sessions end (Spring Boot registers this listener). */
    @Bean
    public HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, SessionRegistry sessionRegistry) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                // Public pages and static files
                .requestMatchers("/css/**", "/", "/about", "/guide",
                                 "/register", "/login", "/access-denied", "/error").permitAll()
                // Admin console: ADMIN only
                .requestMatchers("/admin/**").hasRole("ADMIN")
                // Fitting Service features: fitters and admins log sessions, only admins delete them
                .requestMatchers("/clubs/*/fittings/**").hasAnyRole("FITTER", "ADMIN")
                .requestMatchers(HttpMethod.POST, "/fittings/*/delete").hasRole("ADMIN")
                // Order matters: /clubs/new must be matched BEFORE the public /clubs/{id} rule
                .requestMatchers("/clubs/new").authenticated()
                // Read-only club pages are public
                .requestMatchers(HttpMethod.GET, "/clubs", "/clubs/{id}").permitAll()
                // Everything else (POST /clubs, edit, delete...) needs a login.
                // Edit/delete are further limited by role and ownership in ClubPermissions.
                .anyRequest().authenticated()
            )
            .formLogin(form -> form
                .loginPage("/login")
                .defaultSuccessUrl("/", false)
                .failureUrl("/login?error")
                .permitAll()
            )
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout")
                .permitAll()
            )
            .sessionManagement(session -> session
                .maximumSessions(-1)                 // no limit on sessions per user...
                .sessionRegistry(sessionRegistry)    // ...but record them so they can be expired
                .expiredUrl("/login?expired")
            )
            .exceptionHandling(ex -> ex.accessDeniedPage("/access-denied"));
        // CSRF protection stays ON (default); every Thymeleaf th:action form gets a token automatically.
        return http.build();
    }
}
