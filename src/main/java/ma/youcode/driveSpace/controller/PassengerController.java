package ma.youcode.driveSpace.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.youcode.driveSpace.dto.PassengerRequest;
import ma.youcode.driveSpace.dto.PassengerResponse;
import ma.youcode.driveSpace.dto.ReservationResponse;
import ma.youcode.driveSpace.service.PassengerService;
import ma.youcode.driveSpace.service.ReservationService;

@RestController
@RequestMapping("/api/passengers")
@RequiredArgsConstructor
public class PassengerController {

  private final PassengerService passengerService;
  private final ReservationService reservationService;

  @GetMapping
  public List<PassengerResponse> findAll() {
    return passengerService.findAll();
  }

  @GetMapping("/search")
  public List<PassengerResponse> search(@RequestParam(required = false) String name,
      @RequestParam(required = false) String email) {
    return passengerService.search(name, email);
  }

  @GetMapping("/{id}")
  public PassengerResponse findById(@PathVariable Long id) {
    return passengerService.findById(id);
  }

  @PutMapping("/{id}")
  public PassengerResponse update(@PathVariable Long id, @Valid @RequestBody PassengerRequest request) {
    return passengerService.update(id, request);
  }

  @GetMapping("/{id}/reservations")
  public List<ReservationResponse> reservationHistory(@PathVariable Long id) {
    return reservationService.findByPassenger(id);
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> delete(@PathVariable Long id) {
    passengerService.delete(id);
    return ResponseEntity.noContent().build();
  }
}
