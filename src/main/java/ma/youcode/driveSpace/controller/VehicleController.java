package ma.youcode.driveSpace.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.youcode.driveSpace.dto.VehicleRequest;
import ma.youcode.driveSpace.dto.VehicleResponse;
import ma.youcode.driveSpace.security.AuthenticatedUser;
import ma.youcode.driveSpace.service.VehicleService;

@RestController
@RequestMapping("/api/vehicles")
@RequiredArgsConstructor
public class VehicleController {

  private final VehicleService vehicleService;

  @GetMapping
  public List<VehicleResponse> findAll(@AuthenticationPrincipal AuthenticatedUser user) {
    return vehicleService.findAll(user.getId());
  }

  @GetMapping("/{id}")
  public VehicleResponse findById(@PathVariable Long id,
      @AuthenticationPrincipal AuthenticatedUser user) {
    return vehicleService.findById(id, user.getId());
  }

  @PostMapping
  public ResponseEntity<VehicleResponse> create(@Valid @RequestBody VehicleRequest request,
      @AuthenticationPrincipal AuthenticatedUser user) {
    VehicleResponse created = vehicleService.create(request, user.getId());
    return ResponseEntity.created(URI.create("/api/vehicles/" + created.id())).body(created);
  }

  @PutMapping("/{id}")
  public VehicleResponse update(@PathVariable Long id, @Valid @RequestBody VehicleRequest request,
      @AuthenticationPrincipal AuthenticatedUser user) {
    return vehicleService.update(id, request, user.getId());
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> delete(@PathVariable Long id,
      @AuthenticationPrincipal AuthenticatedUser user) {
    vehicleService.delete(id, user.getId());
    return ResponseEntity.noContent().build();
  }
}
