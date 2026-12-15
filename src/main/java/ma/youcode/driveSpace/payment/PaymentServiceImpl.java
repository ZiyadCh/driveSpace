package ma.youcode.driveSpace.payment;


import ma.youcode.driveSpace.enums.Role;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import ma.youcode.driveSpace.dto.ReservationResponse;
import ma.youcode.driveSpace.enums.ReservationStatus;
import ma.youcode.driveSpace.exception.BusinessRuleException;
import ma.youcode.driveSpace.exception.ForbiddenActionException;
import ma.youcode.driveSpace.exception.ResourceNotFoundException;
import ma.youcode.driveSpace.security.AuthenticatedUser;
import org.springframework.data.domain.Page;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;

import org.springframework.data.domain.Pageable;
import java.math.RoundingMode;
import java.util.List;

@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {


    private final PaymentRepository paymentRepository;
    private final PaymentReservationRepository paymentReservationRepository;
    private final PaymentMapper paymentMapper;

    @Override
    public PaymentResponse pay(PaymentRequest request) {
        AuthenticatedUser user = (AuthenticatedUser) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        Long passengerId = user.getId();

        PaymentReservationInfoDTO reservation = paymentReservationRepository
                .findPaymentInfoById(request.getReservationId())
                .orElseThrow(() -> new ResourceNotFoundException("Reservation not found"));

        if (reservation.status() != ReservationStatus.CONFIRMEE) {
            log.warn("Payment rejected: reservation {} is not confirmed", reservation.id());
            throw new BusinessRuleException("Reservation must be confirmed");
        }

        if (!reservation.passengerId().equals(passengerId)) {
            log.warn("Payment rejected: user {} does not own reservation {}", passengerId, reservation.id());
            throw new ForbiddenActionException("You cannot pay for this reservation");
        }

        if (paymentRepository.existsByReservationIdAndStatut(
                reservation.id(), StatutPayment.PAYE)) {
            log.warn("Payment rejected: reservation {} is already paid", reservation.id());
            throw new BusinessRuleException("Reservation already paid");
        }

        if (user.getRole() != Role.PASSAGER) {
            log.warn("Payment rejected: user {} is not a passenger", user.getId());
            throw new ForbiddenActionException("Only passengers can make payments");
        }

        Payment payment = paymentMapper.toEntity(request);
        payment.setMontant(reservation.totalAmount().setScale(2, RoundingMode.HALF_UP));
        payment.setStatut(StatutPayment.PAYE);

        Payment savedPayment = paymentRepository.save(payment);

        log.info("Payment completed for reservation {}", reservation.id());

        return paymentMapper.toResponse(savedPayment);

    }

    @Override
    @Transactional(readOnly = true)
    public PaymentResponse getPayment(Long id) {
        AuthenticatedUser user = (AuthenticatedUser) SecurityContextHolder
                .getContext().getAuthentication().getPrincipal();
        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Payment " + id + " not found"));

        PaymentReservationInfoDTO reservation = paymentReservationRepository
                .findPaymentInfoById(payment.getReservationId())
                .orElseThrow(() -> new ResourceNotFoundException("Reservation not found"));

        if (!reservation.passengerId().equals(user.getId())) {
            log.warn("Payment access denied: user {} does not own payment {}", user.getId(), id);
            throw new ForbiddenActionException("You cannot access this payment");
        }

        return paymentMapper.toResponse(payment);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PaymentResponse> getMyPayments(Pageable pageable) {

        AuthenticatedUser user = (AuthenticatedUser) SecurityContextHolder
                .getContext().getAuthentication().getPrincipal();

        List<Long> reservationIds = paymentReservationRepository
                .findPaymentInfoByPassengerId(user.getId())
                .stream()
                .map(PaymentReservationInfoDTO::id)
                .toList();

        if (reservationIds.isEmpty()) {
            return Page.empty(pageable);
        }

        return paymentRepository.findByReservationIdIn(reservationIds, pageable)
                .map(paymentMapper::toResponse);
    }

    @Override
    public PaymentResponse refund(Long paymentId) {
        AuthenticatedUser user = (AuthenticatedUser) SecurityContextHolder
                .getContext().getAuthentication().getPrincipal();

        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Payment " + paymentId + " not found"));

        PaymentReservationInfoDTO reservation = paymentReservationRepository
                .findPaymentInfoById(payment.getReservationId())
                .orElseThrow(() -> new ResourceNotFoundException("Reservation not found"));

        if (!reservation.passengerId().equals(user.getId())) {
            log.warn("Refund rejected: user {} does not own payment {}", user.getId(), paymentId);
            throw new ForbiddenActionException("You cannot refund this payment");
        }

        if (reservation.status() != ReservationStatus.ANNULEE
                || payment.getStatut() != StatutPayment.PAYE) {
            log.warn("Refund rejected: payment {} is not eligible for refund", paymentId);
            throw new BusinessRuleException(
                    "Only paid payments for cancelled reservations can be refunded");
        }

        payment.setStatut(StatutPayment.REMBOURSE);

        Payment refundedPayment = paymentRepository.save(payment);

        log.info("Payment {} refunded successfully", paymentId);

        return paymentMapper.toResponse(refundedPayment);

    }


}
