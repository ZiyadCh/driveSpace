package ma.youcode.driveSpace.service;

import ma.youcode.driveSpace.dto.ConductorResponse;
import ma.youcode.driveSpace.dto.PassengerResponse;
import ma.youcode.driveSpace.dto.RegisterConductorRequest;
import ma.youcode.driveSpace.dto.RegisterPassengerRequest;

public interface AuthService {

  ConductorResponse registerConductor(RegisterConductorRequest request);

  PassengerResponse registerPassenger(RegisterPassengerRequest request);
}
