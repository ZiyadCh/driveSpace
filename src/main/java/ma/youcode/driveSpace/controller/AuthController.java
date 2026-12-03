package ma.youcode.driveSpace.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.youcode.driveSpace.dto.ConductorResponse;
import ma.youcode.driveSpace.dto.PassengerResponse;
import ma.youcode.driveSpace.dto.RegisterConductorRequest;
import ma.youcode.driveSpace.dto.RegisterPassengerRequest;
import ma.youcode.driveSpace.service.AuthService;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

  private final AuthService authService;

  @PostMapping("/register/conducteur")
  public ResponseEntity<ConductorResponse> registerConductor(@Valid @RequestBody RegisterConductorRequest request) {
    ConductorResponse created = authService.registerConductor(request);
    return ResponseEntity.status(HttpStatus.CREATED).body(created);
  }

  @PostMapping("/register/passager")
  public ResponseEntity<PassengerResponse> registerPassenger(@Valid @RequestBody RegisterPassengerRequest request) {
    PassengerResponse created = authService.registerPassenger(request);
    return ResponseEntity.status(HttpStatus.CREATED).body(created);
  }
}
