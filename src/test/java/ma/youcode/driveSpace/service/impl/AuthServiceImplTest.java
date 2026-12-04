package ma.youcode.driveSpace.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import ma.youcode.driveSpace.dto.ConductorResponse;
import ma.youcode.driveSpace.dto.PassengerResponse;
import ma.youcode.driveSpace.dto.RegisterConductorRequest;
import ma.youcode.driveSpace.dto.RegisterPassengerRequest;
import ma.youcode.driveSpace.entities.Conductor;
import ma.youcode.driveSpace.entities.Passenger;
import ma.youcode.driveSpace.enums.Role;
import ma.youcode.driveSpace.exception.BusinessRuleException;
import ma.youcode.driveSpace.mapper.ConductorMapper;
import ma.youcode.driveSpace.mapper.PassengerMapper;
import ma.youcode.driveSpace.repository.ConductorRepository;
import ma.youcode.driveSpace.repository.PassengerRepository;
import ma.youcode.driveSpace.repository.UsersRepository;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

  @Mock
  private UsersRepository usersRepository;

  @Mock
  private ConductorRepository conductorRepository;

  @Mock
  private PassengerRepository passengerRepository;

  @Mock
  private ConductorMapper conductorMapper;

  @Mock
  private PassengerMapper passengerMapper;

  @Mock
  private PasswordEncoder passwordEncoder;

  @InjectMocks
  private AuthServiceImpl authService;

  @Test
  void registerConductor_shouldThrowWhenEmailAlreadyUsed() {
    RegisterConductorRequest request = new RegisterConductorRequest(
        "John", "Doe", "john@example.com", "0612345678", "Password123", "LIC-123");

    when(usersRepository.existsByEmail("john@example.com")).thenReturn(true);

    assertThrows(BusinessRuleException.class, () -> authService.registerConductor(request));

    verify(conductorRepository, never()).save(any());
    verify(passwordEncoder, never()).encode(any());
  }

  @Test
  void registerPassenger_shouldThrowWhenEmailAlreadyUsed() {
    RegisterPassengerRequest request = new RegisterPassengerRequest(
        "Jane", "Doe", "jane@example.com", "0612345678", "Password123");

    when(usersRepository.existsByEmail("jane@example.com")).thenReturn(true);

    assertThrows(BusinessRuleException.class, () -> authService.registerPassenger(request));

    verify(passengerRepository, never()).save(any());
    verify(passwordEncoder, never()).encode(any());
  }

  @Test
  void registerConductor_shouldHashPasswordAndAssignRole() {
    RegisterConductorRequest request = new RegisterConductorRequest(
        "John", "Doe", "john@example.com", "0612345678", "Password123", "LIC-123");
    ConductorResponse response = mock(ConductorResponse.class);

    when(usersRepository.existsByEmail("john@example.com")).thenReturn(false);
    when(conductorRepository.existsByLicenseNumber("LIC-123")).thenReturn(false);
    when(passwordEncoder.encode("Password123")).thenReturn("$2a$10$hashed");
    when(conductorRepository.save(any(Conductor.class))).thenAnswer(invocation -> invocation.getArgument(0));
    when(conductorMapper.toResponse(any(Conductor.class))).thenReturn(response);

    ConductorResponse result = authService.registerConductor(request);

    assertEquals(response, result);

    ArgumentCaptor<Conductor> captor = ArgumentCaptor.forClass(Conductor.class);
    verify(conductorRepository).save(captor.capture());
    Conductor saved = captor.getValue();

    assertEquals("$2a$10$hashed", saved.getPassword());
    assertEquals(Role.CONDUCTEUR, saved.getRole());
    assertEquals("john@example.com", saved.getEmail());
    verify(passwordEncoder).encode("Password123");
  }

  @Test
  void registerPassenger_shouldHashPasswordAndAssignRole() {
    RegisterPassengerRequest request = new RegisterPassengerRequest(
        "Jane", "Doe", "jane@example.com", "0612345678", "Password123");
    PassengerResponse response = mock(PassengerResponse.class);

    when(usersRepository.existsByEmail("jane@example.com")).thenReturn(false);
    when(passwordEncoder.encode("Password123")).thenReturn("$2a$10$hashed");
    when(passengerRepository.save(any(Passenger.class))).thenAnswer(invocation -> invocation.getArgument(0));
    when(passengerMapper.toResponse(any(Passenger.class))).thenReturn(response);

    PassengerResponse result = authService.registerPassenger(request);

    assertEquals(response, result);

    ArgumentCaptor<Passenger> captor = ArgumentCaptor.forClass(Passenger.class);
    verify(passengerRepository).save(captor.capture());
    Passenger saved = captor.getValue();

    assertEquals("$2a$10$hashed", saved.getPassword());
    assertEquals(Role.PASSAGER, saved.getRole());
    assertEquals("jane@example.com", saved.getEmail());
    verify(passwordEncoder).encode("Password123");
  }
}
