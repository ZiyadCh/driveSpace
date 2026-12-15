package ma.youcode.driveSpace.payment;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

@DataJpaTest
class PaymentRepositoryTest {

  @Autowired
  private PaymentRepository paymentRepository;

  @Autowired
  private TestEntityManager em;

  @Test
  void save_persistsPaymentAndGeneratesId() {
    Payment saved = paymentRepository.save(payment("100.00"));

    assertThat(saved.getId()).isNotNull();
    assertThat(paymentRepository.count()).isEqualTo(1);
  }

  @Test
  void findById_returnsPayment_whenExists() {
    Payment persisted = em.persistAndFlush(payment("100.00"));
    em.clear();

    Optional<Payment> result = paymentRepository.findById(persisted.getId());

    assertThat(result).isPresent();
    assertThat(result.get().getAmount()).isEqualByComparingTo("100.00");
  }

  @Test
  void findById_returnsEmpty_whenNotFound() {
    assertThat(paymentRepository.findById(999L)).isEmpty();
  }

  @Test
  void findAll_returnsAllPayments() {
    em.persist(payment("10.00"));
    em.persist(payment("20.00"));
    em.flush();

    assertThat(paymentRepository.findAll()).hasSize(2);
  }

  @Test
  void findAll_withPageable_returnsRequestedPage() {
    for (int i = 1; i <= 5; i++) {
      em.persist(payment(i + ".00"));
    }
    em.flush();

    Page<Payment> page = paymentRepository.findAll(PageRequest.of(0, 2));

    assertThat(page.getContent()).hasSize(2);
    assertThat(page.getTotalElements()).isEqualTo(5);
    assertThat(page.getTotalPages()).isEqualTo(3);
  }

  @Test
  void save_updatesExistingPayment() {
    Payment persisted = em.persistAndFlush(payment("100.00"));
    em.clear();

    Payment toUpdate = paymentRepository.findById(persisted.getId()).orElseThrow();
    toUpdate.setAmount(new BigDecimal("250.00"));
    paymentRepository.saveAndFlush(toUpdate);
    em.clear();

    Payment reloaded = paymentRepository.findById(persisted.getId()).orElseThrow();
    assertThat(reloaded.getAmount()).isEqualByComparingTo("250.00");
    assertThat(paymentRepository.count()).isEqualTo(1);
  }

  @Test
  void deleteById_removesPayment() {
    Payment persisted = em.persistAndFlush(payment("100.00"));

    paymentRepository.deleteById(persisted.getId());
    paymentRepository.flush();

    assertThat(paymentRepository.findById(persisted.getId())).isEmpty();
    assertThat(paymentRepository.count()).isZero();
  }

  @Test
  void existsById_returnsTrueOnlyWhenPresent() {
    Payment persisted = em.persistAndFlush(payment("100.00"));

    assertThat(paymentRepository.existsById(persisted.getId())).isTrue();
    assertThat(paymentRepository.existsById(999L)).isFalse();
  }

  private Payment payment(String amount) {
    Payment payment = new Payment();
    payment.setAmount(new BigDecimal(amount));
    return payment;
  }
}
