package ma.youcode.driveSpace.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import ma.youcode.driveSpace.enums.ReservationStatus;
import ma.youcode.driveSpace.exception.BusinessRuleException;
import ma.youcode.driveSpace.exception.ForbiddenActionException;
import ma.youcode.driveSpace.exception.ResourceNotFoundException;

@ExtendWith(MockitoExtension.class)
class PaymentServiceImplTest {

  @Mock
  private PaymentRepository paymentRepository;

  @Mock
  private PaymentReservationRepository paymentReservationRepository;

  @Mock
  private PaymentMapper paymentMapper;

  @InjectMocks
  private PaymentServiceImpl paymentService;

  private PaymentReservationInfoDTO reservation(Long reservationId, Long passengerId, ReservationStatus status) {
    return new PaymentReservationInfoDTO(reservationId, passengerId, new BigDecimal("150.456"), status);
  }

  @Test
  void shouldPayConfirmedReservationSuccessfully() {
    PaymentRequest request = new PaymentRequest(10L, ModePaiement.CARTE, "1234");
    Payment payment = new Payment();
    Payment saved = new Payment();
    PaymentResponse response = new PaymentResponse();

    when(paymentReservationRepository.findPaymentInfoById(10L))
        .thenReturn(Optional.of(reservation(10L, 1L, ReservationStatus.CONFIRMEE)));
    when(paymentRepository.existsByReservationIdAndStatut(10L, StatutPayment.PAYE)).thenReturn(false);
    when(paymentMapper.toEntity(request)).thenReturn(payment);
    when(paymentRepository.save(any(Payment.class))).thenReturn(saved);
    when(paymentMapper.toResponse(saved)).thenReturn(response);

    PaymentResponse result = paymentService.pay(request, 1L);

    assertThat(result).isSameAs(response);
    assertThat(payment.getMontant()).isEqualByComparingTo("150.46");
    assertThat(payment.getStatut()).isEqualTo(StatutPayment.PAYE);
    verify(paymentRepository).save(payment);
  }

  @Test
  void shouldRejectPaymentForNonexistentReservation() {
    PaymentRequest request = new PaymentRequest(99L, ModePaiement.CARTE, "1234");
    when(paymentReservationRepository.findPaymentInfoById(99L)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> paymentService.pay(request, 1L))
        .isInstanceOf(ResourceNotFoundException.class);

    verify(paymentRepository, never()).save(any());
  }

  @Test
  void shouldRejectPaymentByNonOwner() {
    PaymentRequest request = new PaymentRequest(10L, ModePaiement.CARTE, "1234");
    when(paymentReservationRepository.findPaymentInfoById(10L))
        .thenReturn(Optional.of(reservation(10L, 2L, ReservationStatus.CONFIRMEE)));

    assertThatThrownBy(() -> paymentService.pay(request, 1L))
        .isInstanceOf(ForbiddenActionException.class);

    verify(paymentRepository, never()).save(any());
  }

  @Test
  void shouldRejectPaymentForCancelledReservation() {
    PaymentRequest request = new PaymentRequest(10L, ModePaiement.CARTE, "1234");
    when(paymentReservationRepository.findPaymentInfoById(10L))
        .thenReturn(Optional.of(reservation(10L, 1L, ReservationStatus.ANNULEE)));

    assertThatThrownBy(() -> paymentService.pay(request, 1L))
        .isInstanceOf(BusinessRuleException.class);

    verify(paymentRepository, never()).save(any());
  }

  @Test
  void shouldRejectDuplicatePayment() {
    PaymentRequest request = new PaymentRequest(10L, ModePaiement.CARTE, "1234");
    when(paymentReservationRepository.findPaymentInfoById(10L))
        .thenReturn(Optional.of(reservation(10L, 1L, ReservationStatus.CONFIRMEE)));
    when(paymentRepository.existsByReservationIdAndStatut(10L, StatutPayment.PAYE)).thenReturn(true);

    assertThatThrownBy(() -> paymentService.pay(request, 1L))
        .isInstanceOf(BusinessRuleException.class);

    verify(paymentRepository, never()).save(any());
  }

  @Test
  void shouldGetPaymentSuccessfully() {
    Payment payment = new Payment();
    payment.setReservationId(10L);
    PaymentResponse response = new PaymentResponse();

    when(paymentRepository.findById(1L)).thenReturn(Optional.of(payment));
    when(paymentReservationRepository.findPaymentInfoById(10L))
        .thenReturn(Optional.of(reservation(10L, 1L, ReservationStatus.CONFIRMEE)));
    when(paymentMapper.toResponse(payment)).thenReturn(response);

    PaymentResponse result = paymentService.findByIdForPassenger(1L, 1L);

    assertThat(result).isSameAs(response);
  }

  @Test
  void shouldRejectGetPaymentForNonOwner() {
    Payment payment = new Payment();
    payment.setReservationId(10L);

    when(paymentRepository.findById(1L)).thenReturn(Optional.of(payment));
    when(paymentReservationRepository.findPaymentInfoById(10L))
        .thenReturn(Optional.of(reservation(10L, 2L, ReservationStatus.CONFIRMEE)));

    assertThatThrownBy(() -> paymentService.findByIdForPassenger(1L, 1L))
        .isInstanceOf(ForbiddenActionException.class);
  }

  @Test
  void shouldGetMyPaymentsSuccessfully() {
    Payment payment = new Payment();
    payment.setReservationId(10L);
    PaymentResponse response = new PaymentResponse();
    PageRequest pageable = PageRequest.of(0, 5);

    when(paymentReservationRepository.findPaymentInfoByPassengerId(1L))
        .thenReturn(List.of(reservation(10L, 1L, ReservationStatus.CONFIRMEE)));
    when(paymentRepository.findByReservationIdIn(List.of(10L), pageable))
        .thenReturn(new PageImpl<>(List.of(payment), pageable, 1));
    when(paymentMapper.toResponse(payment)).thenReturn(response);

    Page<PaymentResponse> result = paymentService.findMyPayments(1L, pageable);

    assertThat(result.getContent()).containsExactly(response);
    assertThat(result.getTotalElements()).isEqualTo(1);
  }

  @Test
  void shouldReturnEmptyPageWhenPassengerHasNoReservations() {
    PageRequest pageable = PageRequest.of(0, 5);
    when(paymentReservationRepository.findPaymentInfoByPassengerId(1L)).thenReturn(List.of());

    Page<PaymentResponse> result = paymentService.findMyPayments(1L, pageable);

    assertThat(result).isEmpty();
    verify(paymentRepository, never()).findByReservationIdIn(any(), any());
  }

  @Test
  void shoundNotRefundAfter24Hours() {
    Payment payment = new Payment();
    //
    payment.setDate(LocalDateTime.now().minusHours(24));

    payment.setReservationId(10L);
    payment.setStatut(StatutPayment.PAYE);

    assertThatThrownBy(() -> paymentService.refund(1L, 1L))
        .isInstanceOf(ForbiddenActionException.class);

    verify(paymentRepository, never()).save(any());
  }

  @Test
  void shouldRefundCancelledReservationSuccessfully() {
    Payment payment = new Payment();
    payment.setReservationId(10L);
    payment.setStatut(StatutPayment.PAYE);
    PaymentResponse response = new PaymentResponse();

    when(paymentRepository.findById(1L)).thenReturn(Optional.of(payment));
    when(paymentReservationRepository.findPaymentInfoById(10L))
        .thenReturn(Optional.of(reservation(10L, 1L, ReservationStatus.ANNULEE)));
    when(paymentRepository.save(payment)).thenReturn(payment);
    when(paymentMapper.toResponse(payment)).thenReturn(response);

    PaymentResponse result = paymentService.refund(1L, 1L);

    assertThat(payment.getStatut()).isEqualTo(StatutPayment.REMBOURSE);
    assertThat(result).isSameAs(response);
  }

  @Test
  void shouldRejectRefundForNonOwner() {
    Payment payment = new Payment();
    payment.setReservationId(10L);
    payment.setStatut(StatutPayment.PAYE);

    when(paymentRepository.findById(1L)).thenReturn(Optional.of(payment));
    when(paymentReservationRepository.findPaymentInfoById(10L))
        .thenReturn(Optional.of(reservation(10L, 2L, ReservationStatus.ANNULEE)));

    assertThatThrownBy(() -> paymentService.refund(1L, 1L))
        .isInstanceOf(ForbiddenActionException.class);

    verify(paymentRepository, never()).save(any());
  }

  @Test
  void shouldRejectRefundForConfirmedReservation() {
    Payment payment = new Payment();
    payment.setReservationId(10L);
    payment.setStatut(StatutPayment.PAYE);

    when(paymentRepository.findById(1L)).thenReturn(Optional.of(payment));
    when(paymentReservationRepository.findPaymentInfoById(10L))
        .thenReturn(Optional.of(reservation(10L, 1L, ReservationStatus.CONFIRMEE)));

    assertThatThrownBy(() -> paymentService.refund(1L, 1L))
        .isInstanceOf(BusinessRuleException.class);

    verify(paymentRepository, never()).save(any());
  }

  @Test
  void shouldRejectRefundForNonPaidPayment() {
    Payment payment = new Payment();
    payment.setReservationId(10L);
    payment.setStatut(StatutPayment.REMBOURSE);

    when(paymentRepository.findById(1L)).thenReturn(Optional.of(payment));
    when(paymentReservationRepository.findPaymentInfoById(10L))
        .thenReturn(Optional.of(reservation(10L, 1L, ReservationStatus.ANNULEE)));

    assertThatThrownBy(() -> paymentService.refund(1L, 1L))
        .isInstanceOf(BusinessRuleException.class);

    verify(paymentRepository, never()).save(any());
  }
}
