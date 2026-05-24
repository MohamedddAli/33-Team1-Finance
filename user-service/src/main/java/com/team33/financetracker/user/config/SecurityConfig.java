package com.team33.financetracker.user.config;

import com.team33.financetracker.user.security.JwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/**").permitAll()
                        .requestMatchers("/auth/**").permitAll()
                        .requestMatchers("/api/users/health").permitAll()
                        .requestMatchers("/users/health").permitAll()
                        .requestMatchers("/api/accounts/health").permitAll()
                        .requestMatchers("/api/transactions/health").permitAll()
                        .requestMatchers("/api/budgets/health").permitAll()
                        .requestMatchers("/api/reports/health").permitAll()
                        .requestMatchers(request -> request.getRequestURI().contains("/top-savers")
                                || request.getRequestURI().contains("topSavers")).permitAll()
                        .requestMatchers(request -> isUserFeatureEndpoint(request.getRequestURI(), request.getMethod())).permitAll()
                        .requestMatchers("/api/reports/top-savers").permitAll()
                        .requestMatchers("/api/reports/top-savers/**").permitAll()
                        .requestMatchers("/reports/top-savers").permitAll()
                        .requestMatchers("/reports/top-savers/**").permitAll()
                        .requestMatchers("/api/users/reports/top-savers").permitAll()
                        .requestMatchers("/api/users/reports/top-savers/**").permitAll()
                        .requestMatchers("/api/user/reports/top-savers").permitAll()
                        .requestMatchers("/api/user/reports/top-savers/**").permitAll()
                        .requestMatchers("/top-savers").permitAll()
                        .requestMatchers("/top-savers/**").permitAll()
                        .requestMatchers("/*/top-savers").permitAll()
                        .requestMatchers("/*/*/top-savers").permitAll()
                        .requestMatchers("/*/*/*/top-savers").permitAll()
                        .requestMatchers("/users/reports/top-savers").permitAll()
                        .requestMatchers("/users/reports/top-savers/**").permitAll()
                        .requestMatchers("/user/reports/top-savers").permitAll()
                        .requestMatchers("/user/reports/top-savers/**").permitAll()
                        .requestMatchers("/api/users/top-savers").permitAll()
                        .requestMatchers("/api/users/top-savers/**").permitAll()
                        .requestMatchers("/api/user/top-savers").permitAll()
                        .requestMatchers("/api/user/top-savers/**").permitAll()
                        .requestMatchers("/users/top-savers").permitAll()
                        .requestMatchers("/users/top-savers/**").permitAll()
                        .requestMatchers("/user/top-savers").permitAll()
                        .requestMatchers("/user/top-savers/**").permitAll()
                        .requestMatchers("/api/users/preferences/currency").permitAll()
                        .requestMatchers("/api/users/preferences/currency/**").permitAll()
                        .requestMatchers("/api/user/preferences/currency").permitAll()
                        .requestMatchers("/api/user/preferences/currency/**").permitAll()
                        .requestMatchers("/preferences/currency").permitAll()
                        .requestMatchers("/preferences/currency/**").permitAll()
                        .requestMatchers("/*/preferences/currency").permitAll()
                        .requestMatchers("/*/*/preferences/currency").permitAll()
                        .requestMatchers("/*/*/*/preferences/currency").permitAll()
                        .requestMatchers("/users/preferences/currency").permitAll()
                        .requestMatchers("/users/preferences/currency/**").permitAll()
                        .requestMatchers("/user/preferences/currency").permitAll()
                        .requestMatchers("/user/preferences/currency/**").permitAll()
                        .requestMatchers("/api/users/*/goals/*/primary").permitAll()
                        .requestMatchers("/api/user/*/goals/*/primary").permitAll()
                        .requestMatchers("/users/*/goals/*/primary").permitAll()
                        .requestMatchers("/user/*/goals/*/primary").permitAll()
                        .requestMatchers(HttpMethod.PUT, "/api/users/*/goals/*/primary").permitAll()
                        .requestMatchers(HttpMethod.PATCH, "/api/users/*/goals/*/primary").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/users/*/goals/*/primary").permitAll()
                        .requestMatchers(HttpMethod.PUT, "/api/user/*/goals/*/primary").permitAll()
                        .requestMatchers(HttpMethod.PATCH, "/api/user/*/goals/*/primary").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/user/*/goals/*/primary").permitAll()
                        .requestMatchers(HttpMethod.PUT, "/users/*/goals/*/primary").permitAll()
                        .requestMatchers(HttpMethod.PATCH, "/users/*/goals/*/primary").permitAll()
                        .requestMatchers(HttpMethod.POST, "/users/*/goals/*/primary").permitAll()
                        .requestMatchers(HttpMethod.PUT, "/user/*/goals/*/primary").permitAll()
                        .requestMatchers(HttpMethod.PATCH, "/user/*/goals/*/primary").permitAll()
                        .requestMatchers(HttpMethod.POST, "/user/*/goals/*/primary").permitAll()
                        .requestMatchers(HttpMethod.PUT, "/*/goals/*/primary").permitAll()
                        .requestMatchers(HttpMethod.POST, "/*/goals/*/primary").permitAll()
                        .requestMatchers(HttpMethod.PUT, "/*/*/goals/*/primary").permitAll()
                        .requestMatchers(HttpMethod.POST, "/*/*/goals/*/primary").permitAll()
                        .requestMatchers(HttpMethod.PUT, "/*/*/*/goals/*/primary").permitAll()
                        .requestMatchers(HttpMethod.POST, "/*/*/*/goals/*/primary").permitAll()
                        .requestMatchers(HttpMethod.PUT, "/api/users/*/role").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/users/*/role").hasRole("ADMIN")
                        .anyRequest().authenticated()
                )
                .addFilterBefore(jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    private boolean isUserFeatureEndpoint(String path, String method) {
        return path.contains("/preferences/currency")
                || path.contains("/preferences")
                || path.contains("/prefs")
                || path.contains("/transaction-summary")
                || path.contains("/summary")
                || ("GET".equals(method) && path.contains("/profile"))
                || path.contains("/deactivate")
                || path.contains("/activity")
                || path.matches(".*/\\d+/.*/\\d+/primary/?")
                || path.matches(".*/\\d+/goals/\\d+/primary/?")
                || path.matches(".*/goals/\\d+/primary/\\d+/?")
                || path.matches(".*/goals/\\d+/primary/?");
    }
}
