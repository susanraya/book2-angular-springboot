package app.security;

import app.model.SessionRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Reads the opaque session token off every request through {@link TokenAuthenticationFilter}. Only
 * sign-in, sign-up and the health/API-doc endpoints are reachable without a valid session; every
 * other request (NFR-003) requires one, and a signed-out caller is turned back with a 401 {@code
 * ApiError} before any handler runs, so no shelf or book data is ever returned to them.
 */
@Configuration
public class SecurityConfig {

  @Bean
  SecurityFilterChain securityFilterChain(
      HttpSecurity http,
      SessionRepository sessionRepository,
      ApiAuthenticationEntryPoint authenticationEntryPoint)
      throws Exception {
    return http.csrf(csrf -> csrf.disable())
        .sessionManagement(
            session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .anonymous(anonymous -> anonymous.disable())
        .exceptionHandling(exceptionHandling ->
            exceptionHandling.authenticationEntryPoint(authenticationEntryPoint))
        .authorizeHttpRequests(requests ->
            requests
                .requestMatchers(
                    "/health",
                    "/api/auth/sign-in",
                    "/api/auth/sign-up",
                    "/v3/api-docs/**",
                    "/swagger-ui/**",
                    "/swagger-ui.html")
                .permitAll()
                .anyRequest()
                .authenticated())
        .addFilterBefore(
            new TokenAuthenticationFilter(sessionRepository),
            UsernamePasswordAuthenticationFilter.class)
        .build();
  }
}
