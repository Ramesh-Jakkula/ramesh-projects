package com.social.userservice.config;

import com.social.common.jwt.JwtProperties;
import com.social.common.jwt.JwtService;
import com.social.common.exception.GlobalExceptionHandler;
import com.social.common.security.JwtAuthenticationFilter;
import org.springframework.boot.actuate.autoconfigure.security.servlet.EndpointRequest;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Security wiring for user-service. Public surface: actuator, OpenAPI docs,
 * public profile reads and the internal RPC surface ({@code /internal/**},
 * network-protected, not routed by the gateway). Everything else requires a
 * valid bearer JWT.
 *
 * <p>CORS is intentionally NOT configured here: browsers only ever talk to
 * the api-gateway (port 8080), whose {@code spring.cloud.gateway.globalcors}
 * settings are the single CORS source for the whole platform.
 */
@Configuration
@Import(GlobalExceptionHandler.class)
@EnableWebSecurity
@EnableConfigurationProperties(JwtProperties.class)
public class SecurityConfig {

    /**
     * Provides the BCrypt password encoder used for credential storage.
     *
     * @return BCrypt encoder with cost factor 12
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    /**
     * Builds the JWT service from configured properties.
     *
     * @param properties JWT secret and TTL settings
     * @return configured JWT service
     */
    @Bean
    public JwtService jwtService(JwtProperties properties) {
        return new JwtService(properties);
    }

    /**
     * Defines the stateless security chain: permit actuator, docs, public
     * profile reads and internal RPC; everything else needs a valid JWT.
     *
     * @param http      Spring Security DSL
     * @param jwtService filter inserted before standard processing
     * @return the built filter chain
     * @throws Exception on configuration errors
     */
    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtService jwtService) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(EndpointRequest.toAnyEndpoint()).permitAll()
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers("/api/users/me", "/api/users/me/**").authenticated()
                        .requestMatchers(HttpMethod.GET,
                                "/api/users/*",
                                "/api/users/*/followers",
                                "/api/users/*/following").permitAll()
                        .requestMatchers("/internal/**").permitAll()
                        .requestMatchers(
                                "/api/auth/register",
                                "/api/auth/login",
                                "/api/auth/refresh"
                        ).permitAll()
                        .anyRequest().authenticated())
                .exceptionHandling(handler ->
                        handler.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .addFilterBefore(
                        new JwtAuthenticationFilter(jwtService),
                        UsernamePasswordAuthenticationFilter.class
                );
        return http.build();
    }

}
