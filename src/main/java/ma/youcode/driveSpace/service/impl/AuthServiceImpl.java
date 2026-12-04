package ma.youcode.driveSpace.service.impl;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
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
import ma.youcode.driveSpace.service.AuthService;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

  private final UsersRepository usersRepository;
  private final ConductorRepository conductorRepository;
  private final PassengerRepository passengerRepository;
  private final ConductorMapper conductorMapper;
  private final PassengerMapper passengerMapper;
  private final PasswordEncoder passwordEncoder;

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

    return passengerMapper.toResponse(passengerRepository.save(passenger));
  }
}
