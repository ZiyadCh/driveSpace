package ma.youcode.driveSpace.payment;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import ma.youcode.driveSpace.entities.Reservation;

public interface PaymentReservationRepository extends Repository<Reservation, Long> {

    @Query("""
        SELECT new ma.youcode.driveSpace.payment.PaymentReservationInfoDTO(
            r.id,
            r.passenger.id,
            r.totalAmount,
            r.status
        )
        FROM Reservation r
        WHERE r.id = :reservationId
    """)
    Optional<PaymentReservationInfoDTO> findPaymentInfoById(
            @Param("reservationId") Long reservationId
    );

    @Query("""
        SELECT new ma.youcode.driveSpace.payment.PaymentReservationInfoDTO(
            r.id,
            r.passenger.id,
            r.totalAmount,
            r.status
        )
        FROM Reservation r
        WHERE r.passenger.id = :passengerId
    """)
    List<PaymentReservationInfoDTO> findPaymentInfoByPassengerId(
            @Param("passengerId") Long passengerId
    );
}