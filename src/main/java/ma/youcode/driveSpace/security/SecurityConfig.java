package ma.youcode.driveSpace.security;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import tools.jackson.databind.ObjectMapper;

@Configuration
@RequiredArgsConstructor
public class SecurityConfig {

  private final JwtAuthenticationFilter jwtAuthenticationFilter;
  private final ObjectMapper objectMapper;

  @Bean
  public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
    http.cors(Customizer.withDefaults()); // add this
    http.csrf(csrf -> csrf.disable());
    http.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));

    http.authorizeHttpRequests(auth -> auth
        .requestMatchers("/api/auth/login", "/api/auth/refresh", "/api/auth/logout",
            "/api/auth/register/conducteur", "/api/auth/register/passager")
        .permitAll()

        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()

        .requestMatchers(HttpMethod.GET, "/api/conductors", "/api/conductors/search/**")
        .hasAnyRole("CONDUCTEUR", "PASSAGER")
        .requestMatchers(HttpMethod.GET, "/api/passengers", "/api/passengers/search/**")
        .hasAnyRole("CONDUCTEUR", "PASSAGER")

        .requestMatchers("/api/conductors/**").hasRole("CONDUCTEUR")
        .requestMatchers("/api/vehicles/**").hasRole("CONDUCTEUR")
        .requestMatchers(HttpMethod.POST, "/api/trip/**").hasRole("CONDUCTEUR")
        .requestMatchers(HttpMethod.PATCH, "/api/trip/**").hasRole("CONDUCTEUR")
        .requestMatchers(HttpMethod.DELETE, "/api/trip/**").hasRole("CONDUCTEUR")
        .requestMatchers(HttpMethod.GET, "/api/trip/*/reservations").hasRole("CONDUCTEUR")

        .requestMatchers("/api/passengers/**").hasRole("PASSAGER")
        .requestMatchers("/api/reservations/**").hasRole("PASSAGER")
        .requestMatchers("/api/paiements/**").hasRole("PASSAGER")

        .requestMatchers(HttpMethod.GET, "/api/trip/search", "/api/trip/search/**").hasRole("PASSAGER")
        .requestMatchers(HttpMethod.GET, "/api/trip/**").permitAll()

        .anyRequest().authenticated());

    http.exceptionHandling(ex -> ex
        .authenticationEntryPoint((request, response, e) -> writeSecurityError(request, response, 401, "UNAUTHORIZED",
            "Authentication required or invalid token"))
        .accessDeniedHandler((request, response, e) -> writeSecurityError(request, response, 403, "FORBIDDEN",
            "Access denied")));

    http.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

    return http.build();
  }

  @Bean
  public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
  }

  @Bean
  public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
    return config.getAuthenticationManager();
  }

  @Bean
  public CorsConfigurationSource corsConfigurationSource() {
    CorsConfiguration config = new CorsConfiguration();
    config.setAllowedOrigins(List.of("http://localhost:4200"));
    config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
    config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
    config.setAllowCredentials(true);

    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/api/**", config);
    return source;
  }

  private void writeSecurityError(HttpServletRequest request, HttpServletResponse response,
      int status, String type, String message) throws IOException {

    Map<String, Object> body = Map.of(
        "timestamp", Instant.now().toString(),
        "code", status,
        "type", type,
        "message", message,
        "chemin", request.getRequestURI());

    response.setStatus(status);
    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
    objectMapper.writeValue(response.getWriter(), body);
  }
}
