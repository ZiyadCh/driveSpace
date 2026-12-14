package ma.youcode.driveSpace.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.youcode.driveSpace.dto.ReservationRequest;
import ma.youcode.driveSpace.dto.ReservationResponse;
import ma.youcode.driveSpace.security.AuthenticatedUser;
import ma.youcode.driveSpace.service.ReservationService;

@RestController
@RequestMapping("/api/reservations")
@RequiredArgsConstructor
public class ReservationController {

  private final ReservationService reservationService;

  @PostMapping
  public ResponseEntity<ReservationResponse> create(@AuthenticationPrincipal AuthenticatedUser user,
      @Valid @RequestBody ReservationRequest request) {

    ReservationRequest safeRequest = new ReservationRequest(
        user.getId(),
        request.tripId(),
        request.pickupCity(),
        request.dropoffCity(),
        request.seats());

    ReservationResponse created = reservationService.create(safeRequest);
    return ResponseEntity.created(URI.create("/api/reservations/" + created.id())).body(created);
  }

  @GetMapping
  public List<ReservationResponse> findAll(@AuthenticationPrincipal AuthenticatedUser user) {
    return reservationService.findByPassenger(user.getId());
  }

  @GetMapping("/{id}")
  public ReservationResponse findById(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser user) {
    ReservationResponse reservation = reservationService.findById(id);
    if (!reservation.passengerId().equals(user.getId())) {
      throw new ma.youcode.driveSpace.exception.ForbiddenActionException("You can only access your own reservations.");
    }
    return reservation;
  }

  @GetMapping("/passenger/{passengerId}")
  public List<ReservationResponse> findByPassenger(@PathVariable Long passengerId,
      @AuthenticationPrincipal AuthenticatedUser user) {
    if (!passengerId.equals(user.getId())) {
      throw new ma.youcode.driveSpace.exception.ForbiddenActionException("You can only access your own reservations.");
    }
    return reservationService.findByPassenger(passengerId);
  }

  @PatchMapping("/{id}/cancel")
  public ResponseEntity<Void> cancel(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser user) {
    reservationService.cancel(id, user.getId());
    return ResponseEntity.noContent().build();
  }
}
