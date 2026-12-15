package com.eventflow.user.config;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

  @Bean
  public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
  }

  @Bean
  public SecurityFilterChain securityFilterChain(
    HttpSecurity http) throws Exception {

    http
      .csrf(AbstractHttpConfigurer::disable)

      .sessionManagement(session -> session
        .sessionCreationPolicy(
          SessionCreationPolicy.STATELESS))

      .formLogin(AbstractHttpConfigurer::disable)

      .httpBasic(AbstractHttpConfigurer::disable)

      .authorizeHttpRequests(auth -> auth
        .dispatcherTypeMatchers(
          DispatcherType.ERROR).permitAll()

        .requestMatchers(
          HttpMethod.POST,
          "/api/auth/register",
          "/api/auth/login"
        ).permitAll()

        .requestMatchers(
          HttpMethod.GET,
          "/.well-known/jwks.json",
          "/actuator/health",
          "/actuator/health/liveness",
          "/actuator/health/readiness"
        ).permitAll()

        .requestMatchers(
          HttpMethod.GET,
          "/api/users/me"
        ).hasAuthority("SCOPE_profile:read")
        .requestMatchers(
          HttpMethod.PATCH,
          "/api/users/me"
        ).hasAuthority("SCOPE_profile:write")

        .requestMatchers(
          HttpMethod.GET,
          "/v3/api-docs",
          "/v3/api-docs/**",
          "/v3/api-docs.yaml",
          "/swagger-ui.html",
          "/swagger-ui/**"
        ).permitAll()

        .requestMatchers(
          HttpMethod.GET,
          "/livez",
          "/readyz"
        ).permitAll()

        .requestMatchers(
          HttpMethod.POST,
          "/actuator/refresh"
        ).permitAll()

        .anyRequest().denyAll()
      )

      .oauth2ResourceServer(oauth2 -> oauth2
        .jwt(Customizer.withDefaults()))

      .exceptionHandling(exceptions -> exceptions
        .authenticationEntryPoint(
          new BearerTokenAuthenticationEntryPoint()
        ));

    return http.build();
  }
}