package ma.youcode.driveSpace.paiement;

import java.net.URI;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.youcode.driveSpace.paiement.dto.PaymentRequest;
import ma.youcode.driveSpace.paiement.dto.PaymentResponse;
import ma.youcode.driveSpace.paiement.service.PaymentService;
import ma.youcode.driveSpace.security.AuthenticatedUser;

@RestController
@RequestMapping("/api/paiements")
@RequiredArgsConstructor
@PreAuthorize("hasRole('PASSAGER')")
public class PaymentController {

  private final PaymentService paymentService;

  @PostMapping
  public ResponseEntity<PaymentResponse> pay(@AuthenticationPrincipal AuthenticatedUser user,
      @Valid @RequestBody PaymentRequest request) {
    PaymentResponse created = paymentService.pay(request, user.getId());
    return ResponseEntity.created(URI.create("/api/paiements/" + created.id())).body(created);
  }

  @GetMapping("/{id}")
  public PaymentResponse findById(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser user) {
    return paymentService.findByIdForPassenger(id, user.getId());
  }

  @GetMapping("/mes-paiements")
  public Page<PaymentResponse> findMyPayments(@AuthenticationPrincipal AuthenticatedUser user, Pageable pageable) {
    return paymentService.findMyPayments(user.getId(), pageable);
  }

  @PostMapping("/{id}/remboursement")
  public PaymentResponse refund(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser user) {
    return paymentService.refund(id, user.getId());
  }
}
