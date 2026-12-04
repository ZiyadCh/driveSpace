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
import ma.youcode.driveSpace.dto.ConductorRequest;
import ma.youcode.driveSpace.dto.ConductorResponse;
import ma.youcode.driveSpace.service.ConductorService;

@RestController
@RequestMapping("/api/conductors")
@RequiredArgsConstructor
public class ConductorController {

  private final ConductorService conductorService;

  @GetMapping
  public List<ConductorResponse> findAll() {
    return conductorService.findAll();
  }

  @GetMapping("/search")
  public List<ConductorResponse> search(@RequestParam(required = false) String name,
      @RequestParam(required = false) String email) {
    return conductorService.search(name, email);
  }

  @GetMapping("/{id}")
  public ConductorResponse findById(@PathVariable Long id) {
    return conductorService.findById(id);
  }

  @PutMapping("/{id}")
  public ConductorResponse update(@PathVariable Long id, @Valid @RequestBody ConductorRequest request) {
    return conductorService.update(id, request);
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> delete(@PathVariable Long id) {
    conductorService.delete(id);
    return ResponseEntity.noContent().build();
  }
}
