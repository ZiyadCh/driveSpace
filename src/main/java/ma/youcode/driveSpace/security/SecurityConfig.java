package ma.youcode.driveSpace.security;

import java.io.IOException;
import java.util.Map;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import tools.jackson.databind.ObjectMapper;

@Configuration
public class SecurityConfig {

  private final ObjectMapper objectMapper;

  public SecurityConfig(ObjectMapper objectMapper) {
    this.objectMapper = objectMapper;
  }

  @Bean
  public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

    http.csrf(csrf -> csrf.disable());

    http.sessionManagement(session -> session
        .sessionCreationPolicy(SessionCreationPolicy.STATELESS));

    http.authorizeHttpRequests(auth -> auth
        .requestMatchers("/api/auth/**").permitAll()
        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
        .requestMatchers("/api/vehicles/**").hasRole("CONDUCTEUR")
        .requestMatchers(HttpMethod.POST, "/api/trip/**").hasRole("CONDUCTEUR")
        .requestMatchers(HttpMethod.PUT, "/api/trip/**").hasRole("CONDUCTEUR")
        .requestMatchers(HttpMethod.PATCH, "/api/trip/**").hasRole("CONDUCTEUR")
        .requestMatchers(HttpMethod.DELETE, "/api/trip/**").hasRole("CONDUCTEUR")
        .requestMatchers(HttpMethod.POST, "/api/reservations/**").hasRole("PASSAGER")
        .requestMatchers(HttpMethod.GET, "/api/reservations/**").hasRole("PASSAGER")
        .requestMatchers(HttpMethod.PATCH, "/api/reservations/**").hasRole("PASSAGER")
        .anyRequest().authenticated());

    http.httpBasic(Customizer.withDefaults());

    http.exceptionHandling(errors -> errors
        .authenticationEntryPoint((request, response, exception) -> writeError(request, response,
            HttpServletResponse.SC_UNAUTHORIZED, "Unauthorized"))
        .accessDeniedHandler((request, response, exception) -> writeError(request, response,
            HttpServletResponse.SC_FORBIDDEN, "Forbidden")));

    return http.build();
  }

  @Bean
  public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
  }

  private void writeError(HttpServletRequest request, HttpServletResponse response,
      int status, String message) throws IOException {

    Map<String, Object> body = Map.of(
        "type", "about:blank",
        "title", message,
        "status", status,
        "detail", message,
        "path", request.getRequestURI());

    response.setStatus(status);
    response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
    objectMapper.writeValue(response.getWriter(), body);
  }
}
