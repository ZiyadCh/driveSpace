package ma.youcode.driveSpace.payment;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

@DataJpaTest
class PaymentRepositoryTest {

  @Autowired
  private PaymentRepository paymentRepository;

  @Test
  void existsByReservationIdAndStatut_returnsTrueOnlyForMatchingPaidPayment() {
    paymentRepository.save(payment(10L, StatutPayment.PAYE));
    paymentRepository.save(payment(10L, StatutPayment.REMBOURSE));
    paymentRepository.save(payment(11L, StatutPayment.PAYE));

    assertThat(paymentRepository.existsByReservationIdAndStatut(10L, StatutPayment.PAYE)).isTrue();
    assertThat(paymentRepository.existsByReservationIdAndStatut(10L, StatutPayment.REMBOURSE)).isTrue();
    assertThat(paymentRepository.existsByReservationIdAndStatut(11L, StatutPayment.REMBOURSE)).isFalse();
    assertThat(paymentRepository.existsByReservationIdAndStatut(99L, StatutPayment.PAYE)).isFalse();
  }

  @Test
  void findByReservationIdIn_returnsPagedPaymentsForPassengerReservations() {
    Payment p1 = paymentRepository.save(payment(10L, StatutPayment.PAYE));
    Payment p2 = paymentRepository.save(payment(11L, StatutPayment.PAYE));
    paymentRepository.save(payment(12L, StatutPayment.PAYE));

    Page<Payment> page = paymentRepository.findByReservationIdIn(List.of(10L, 11L), PageRequest.of(0, 10));

    assertThat(page.getTotalElements()).isEqualTo(2);
    assertThat(page.getContent()).extracting(Payment::getId).containsExactlyInAnyOrder(p1.getId(), p2.getId());
    assertThat(page.getContent()).extracting(Payment::getReservationId).containsExactlyInAnyOrder(10L, 11L);
  }

  @Test
  void findByReservationIdIn_returnsEmptyPageWhenNoIdsMatch() {
    paymentRepository.save(payment(10L, StatutPayment.PAYE));

    Page<Payment> page = paymentRepository.findByReservationIdIn(List.of(999L), PageRequest.of(0, 10));

    assertThat(page.getContent()).isEmpty();
    assertThat(page.getTotalElements()).isZero();
  }

  private Payment payment(Long reservationId, StatutPayment statut) {
    Payment payment = new Payment();
    payment.setReservationId(reservationId);
    payment.setMontant(new BigDecimal("50.00"));
    payment.setMode(ModePaiement.CARTE);
    payment.setStatut(statut);
    payment.setCardLastFourDigits("1234");
    payment.setDate(LocalDateTime.now());
    return payment;
  }
}
