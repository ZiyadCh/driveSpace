package ma.youcode.driveSpace.controller;

import java.math.BigDecimal;
import java.net.URI;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.youcode.driveSpace.dto.ReservationResponse;
import ma.youcode.driveSpace.dto.TripRequest;
import ma.youcode.driveSpace.dto.TripResponse;
import ma.youcode.driveSpace.dto.TripSearchResponse;
import ma.youcode.driveSpace.security.AuthenticatedUser;
import ma.youcode.driveSpace.service.ReservationService;
import ma.youcode.driveSpace.service.TripService;

@RestController
@RequestMapping("/api/trip")
@RequiredArgsConstructor
public class TripController {

  private final TripService tripService;
  private final ReservationService reservationService;

  @GetMapping
  public List<TripResponse> findAll() {
    return tripService.findAll();
  }

  @GetMapping("/{id}")
  public TripResponse findById(@PathVariable Long id) {
    return tripService.findById(id);
  }

  @GetMapping("/search")
  public Page<TripResponse> searchTrips(@RequestParam(required = false) String ville_depart,
      @RequestParam(required = false) String ville_arrive,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      @RequestParam(required = false) LocalDateTime date) {
    return tripService.search(ville_depart, ville_arrive, date, PageRequest.of(page, size));
  }

  @GetMapping("/search/segment")
  public Page<TripSearchResponse> searchByStops(
      @RequestParam String fromCity,
      @RequestParam String toCity,
      @RequestParam(required = false) LocalDateTime dayStart,
      @RequestParam(defaultValue = "1") long seats,
      @RequestParam(required = false) BigDecimal maxPrice,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    return tripService.searchByStops(fromCity, toCity, dayStart, seats, maxPrice, PageRequest.of(page, size));
  }

  @PostMapping
  public ResponseEntity<TripResponse> createTrip(@AuthenticationPrincipal AuthenticatedUser user,
      @Valid @RequestBody TripRequest tripRequest) {
    TripRequest safeRequest = new TripRequest(
        user.getId(),
        tripRequest.vehicleId(),
        tripRequest.departureCity(),
        tripRequest.arrivalCity(),
        tripRequest.departureTime(),
        tripRequest.offeredSeats(),
        tripRequest.status(),
        tripRequest.stopPoints());

    TripResponse created = tripService.create(safeRequest);
    return ResponseEntity.created(URI.create("/api/trip/" + created.id())).body(created);
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> delete(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser user) {
    tripService.delete(id, user.getId());
    return ResponseEntity.noContent().build();
  }

  @PatchMapping("/{id}/cancel")
  public ResponseEntity<Void> cancel(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser user) {
    tripService.cancel(id, user.getId());
    return ResponseEntity.noContent().build();
  }

  @GetMapping("/{id}/reservations")
  public List<ReservationResponse> reservations(@PathVariable Long id,
      @AuthenticationPrincipal AuthenticatedUser user) {
    return reservationService.findByTripForConductor(id, user.getId());
  }
}
