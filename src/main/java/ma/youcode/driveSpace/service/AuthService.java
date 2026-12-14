package ma.youcode.driveSpace.service;

import ma.youcode.driveSpace.dto.ConductorResponse;
import ma.youcode.driveSpace.dto.LoginRequest;
import ma.youcode.driveSpace.dto.PassengerResponse;
import ma.youcode.driveSpace.dto.RefreshRequest;
import ma.youcode.driveSpace.dto.RegisterConductorRequest;
import ma.youcode.driveSpace.dto.RegisterPassengerRequest;
import ma.youcode.driveSpace.dto.TokenResponse;

public interface AuthService {

  ConductorResponse registerConductor(RegisterConductorRequest request);

  PassengerResponse registerPassenger(RegisterPassengerRequest request);

  TokenResponse login(LoginRequest request);

  TokenResponse refresh(RefreshRequest request);

  void logout(RefreshRequest request);
}
