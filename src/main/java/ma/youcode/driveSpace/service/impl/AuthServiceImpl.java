package ma.youcode.driveSpace.service.impl;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import ma.youcode.driveSpace.dto.ConductorResponse;
import ma.youcode.driveSpace.dto.LoginRequest;
import ma.youcode.driveSpace.dto.PassengerResponse;
import ma.youcode.driveSpace.dto.RefreshRequest;
import ma.youcode.driveSpace.dto.RegisterConductorRequest;
import ma.youcode.driveSpace.dto.RegisterPassengerRequest;
import ma.youcode.driveSpace.dto.TokenResponse;
import ma.youcode.driveSpace.entities.Conductor;
import ma.youcode.driveSpace.entities.Passenger;
import ma.youcode.driveSpace.entities.RefreshToken;
import ma.youcode.driveSpace.entities.Users;
import ma.youcode.driveSpace.enums.Role;
import ma.youcode.driveSpace.exception.BusinessRuleException;
import ma.youcode.driveSpace.mapper.ConductorMapper;
import ma.youcode.driveSpace.mapper.PassengerMapper;
import ma.youcode.driveSpace.repository.ConductorRepository;
import ma.youcode.driveSpace.repository.PassengerRepository;
import ma.youcode.driveSpace.repository.RefreshTokenRepository;
import ma.youcode.driveSpace.repository.UsersRepository;
import ma.youcode.driveSpace.security.AuthenticatedUser;
import ma.youcode.driveSpace.security.JwtProperties;
import ma.youcode.driveSpace.security.JwtService;
import ma.youcode.driveSpace.service.AuthService;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

  private final UsersRepository usersRepository;
  private final ConductorRepository conductorRepository;
  private final PassengerRepository passengerRepository;
  private final RefreshTokenRepository refreshTokenRepository;
  private final ConductorMapper conductorMapper;
  private final PassengerMapper passengerMapper;
  private final PasswordEncoder passwordEncoder;
  private final AuthenticationManager authenticationManager;
  private final JwtService jwtService;
  private final JwtProperties jwtProperties;

  private final SecureRandom secureRandom = new SecureRandom();

  @Override
  @Transactional
  public ConductorResponse registerConductor(RegisterConductorRequest request) {
    if (usersRepository.existsByEmail(request.email())) {
      throw new BusinessRuleException("A user with email " + request.email() + " already exists");
    }
    if (conductorRepository.existsByLicenseNumber(request.licenseNumber())) {
      throw new BusinessRuleException(
          "A conductor with license number " + request.licenseNumber() + " already exists");
    }

    Conductor conductor = new Conductor();
    conductor.setFirstName(request.firstName());
    conductor.setLastName(request.lastName());
    conductor.setEmail(request.email());
    conductor.setPhone(request.phone());
    conductor.setLicenseNumber(request.licenseNumber());
    conductor.setPassword(passwordEncoder.encode(request.password()));
    conductor.setRole(Role.CONDUCTEUR);
    conductor.setActif(true);

    return conductorMapper.toResponse(conductorRepository.save(conductor));
  }

  @Override
  @Transactional
  public PassengerResponse registerPassenger(RegisterPassengerRequest request) {
    if (usersRepository.existsByEmail(request.email())) {
      throw new BusinessRuleException("A user with email " + request.email() + " already exists");
    }

    Passenger passenger = new Passenger();
    passenger.setFirstName(request.firstName());
    passenger.setLastName(request.lastName());
    passenger.setEmail(request.email());
    passenger.setPhone(request.phone());
    passenger.setPassword(passwordEncoder.encode(request.password()));
    passenger.setRole(Role.PASSAGER);
    passenger.setActif(true);

    return passengerMapper.toResponse(passengerRepository.save(passenger));
  }

  @Override
  @Transactional
  public TokenResponse login(LoginRequest request) {
    var authToken = new UsernamePasswordAuthenticationToken(request.email(), request.password());
    var authentication = authenticationManager.authenticate(authToken);

    AuthenticatedUser user = (AuthenticatedUser) authentication.getPrincipal();
    return createTokensForUser(user);
  }

  @Override
  @Transactional
  public TokenResponse refresh(RefreshRequest request) {
    String rawRefreshToken = request.refreshToken();
    String hash = hashToken(rawRefreshToken);

    RefreshToken storedToken = refreshTokenRepository.findByTokenHash(hash)
        .orElseThrow(() -> new BadCredentialsException("Invalid refresh token"));

    if (storedToken.isExpired()) {
      refreshTokenRepository.delete(storedToken);
      throw new BadCredentialsException("Refresh token expired");
    }

    Users user = storedToken.getUser();
    if (!user.isActif()) {
      refreshTokenRepository.delete(storedToken);
      throw new BadCredentialsException("User is disabled");
    }

    refreshTokenRepository.delete(storedToken);

    AuthenticatedUser authenticatedUser = new AuthenticatedUser(user);
    return createTokensForUser(authenticatedUser);
  }

  @Override
  @Transactional
  public void logout(RefreshRequest request) {
    String hash = hashToken(request.refreshToken());

    refreshTokenRepository.findByTokenHash(hash).ifPresent(refreshTokenRepository::delete);
  }

  private TokenResponse createTokensForUser(AuthenticatedUser user) {
    String accessToken = jwtService.generateToken(user);

    String rawRefreshToken = generateRandomToken();
    String tokenHash = hashToken(rawRefreshToken);

    Users dbUser = usersRepository.getReferenceById(user.getId());
    Instant expiresAt = Instant.now().plusMillis(jwtProperties.refreshExpirationMs());

    RefreshToken refreshToken = new RefreshToken(dbUser, tokenHash, expiresAt);
    refreshTokenRepository.save(refreshToken);

    return new TokenResponse(accessToken, rawRefreshToken);
  }

  private String generateRandomToken() {
    byte[] bytes = new byte[64];
    secureRandom.nextBytes(bytes);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  }

  private String hashToken(String rawToken) {
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      byte[] hash = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(hash);
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 not available", e);
    }
  }
}
