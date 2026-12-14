package ma.youcode.driveSpace.security;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.stereotype.Service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {

  private final SecretKey key;
  private final long expirationMs;

  public JwtService(JwtProperties properties) {
    this.key = Keys.hmacShaKeyFor(properties.secret().getBytes(StandardCharsets.UTF_8));
    this.expirationMs = properties.expirationMs();
  }

  public String generateToken(AuthenticatedUser user) {
    Instant now = Instant.now();

    return Jwts.builder()
        .subject(String.valueOf(user.getId())) // user id
        .claim("email", user.getUsername())
        .claim("role", user.getRole().name())
        .issuedAt(Date.from(now))
        .expiration(Date.from(now.plusMillis(expirationMs)))
        .signWith(key)
        .compact();
  }

  public TokenData parseToken(String token) {
    Claims claims = Jwts.parser()
        .verifyWith(key)
        .build()
        .parseSignedClaims(token)
        .getPayload();

    Long userId = Long.valueOf(claims.getSubject());
    String email = claims.get("email", String.class);
    String role = claims.get("role", String.class);

    return new TokenData(userId, email, role);
  }

  public boolean isTokenValid(String token) {
    try {
      parseToken(token);
      return true;
    } catch (JwtException | IllegalArgumentException e) {
      return false;
    }
  }

  public record TokenData(Long userId, String email, String role) {
  }
}
