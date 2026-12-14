package ma.youcode.driveSpace.payment;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

  boolean existsByReservationIdAndStatut(Long reservationId, StatutPaiement statut);

}
