package ma.youcode.driveSpace.payment;

import org.springframework.data.domain.Page;
import org.springframework.data.jpa.repository.JpaRepository;

import org.springframework.data.domain.Pageable;
import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

  boolean existsByReservationIdAndStatut(Long reservationId, StatutPayment statut);
  Page<Payment> findByReservationIdIn(
          List<Long> reservationIds,
          Pageable pageable
  );

}
