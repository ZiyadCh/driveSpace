package ma.youcode.driveSpace.payment;


import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import ma.youcode.driveSpace.dto.ReservationResponse;
import ma.youcode.driveSpace.enums.ReservationStatus;
import ma.youcode.driveSpace.exception.BusinessRuleException;
import ma.youcode.driveSpace.exception.ForbiddenActionException;
import ma.youcode.driveSpace.security.AuthenticatedUser;
import ma.youcode.driveSpace.service.ReservationService;
import org.springframework.data.domain.Page;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;

import java.awt.print.Pageable;
import java.math.RoundingMode;

@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {


    private final PaymentRequest paymentRequest ;
    private final PaymentResponse paymentResponse;
    private final PaymentRepository paymentRepository;
    private final ReservationService reservationService;
    private final PaymentMapper paymentMapper;

    @Override
    public PaymentResponse pay(PaymentRequest request) {
        AuthenticatedUser user = (AuthenticatedUser) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        Long passengerId = user.getId();

        ReservationResponse reservation = reservationService.getPaymentInfo(request.getReservationId());

        if (!reservation.passengerId().equals(passengerId)) {
            throw new ForbiddenActionException("You cannot pay for this reservation");
        }

        if (paymentRepository.existsByReservationIdAndStatut(
                reservation.id(), StatutPayment.PAYE)) {
            throw new BusinessRuleException("Reservation already paid");
        }

        Payment payment = paymentMapper.toEntity(request);
        payment.setMontant(reservation.totalAmount().setScale(2, RoundingMode.HALF_UP));
        payment.setStatut(StatutPayment.PAYE);

        Payment savedPayment = paymentRepository.save(payment);

        log.info("Payment completed for reservation {}", reservation.id());

        return paymentMapper.toResponse(savedPayment);

    }

    @Override
    public PaymentResponse getPayment(PaymentRequest request) {
        return null;
    }

    @Override
    public Page<PaymentResponse> getMyPayments(Pageable pageable) {
        return null;
    }

    @Override
    public PaymentResponse refund(Long paymentId) {
        return null;
    }
}
