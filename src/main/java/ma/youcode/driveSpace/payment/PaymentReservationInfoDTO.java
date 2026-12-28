package ma.youcode.driveSpace.payment;

import ma.youcode.driveSpace.enums.ReservationStatus;

import java.math.BigDecimal;

public record PaymentReservationInfoDTO(
        Long id,
        Long passengerId,
        BigDecimal totalAmount,
        ReservationStatus status
) {}