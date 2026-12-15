package ma.youcode.driveSpace.payment;

import ma.youcode.driveSpace.dto.ReservationResponse;
import ma.youcode.driveSpace.enums.ReservationStatus;
import ma.youcode.driveSpace.enums.Role;
import ma.youcode.driveSpace.exception.BusinessRuleException;
import ma.youcode.driveSpace.exception.ForbiddenActionException;
import ma.youcode.driveSpace.exception.ResourceNotFoundException;
import ma.youcode.driveSpace.security.AuthenticatedUser;
import ma.youcode.driveSpace.service.ReservationService;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceImplTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private ReservationService reservationService;

    @Mock
    private PaymentMapper paymentMapper;

    @InjectMocks
    private PaymentServiceImpl paymentService;

    private AuthenticatedUser user;

    @BeforeEach
    void setUp() {
        user = mock(AuthenticatedUser.class);

        lenient().when(user.getId()).thenReturn(1L);
        lenient().when(user.getRole()).thenReturn(Role.PASSAGER);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, List.of())
        );
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private ReservationResponse createReservation(
            Long passengerId, ReservationStatus status) {

        return new ReservationResponse(
                10L, passengerId, 5L,
                1L, "Safi", 1,
                2L, "Marrakech", 2,
                2, new BigDecimal("150.456"),
                LocalDateTime.now(), status
        );
    }

    @Test
    void shouldPayConfirmedReservationSuccessfully() {
        PaymentRequest request = new PaymentRequest(
                10L, ModePaiement.CARTE, "1234"
        );

        ReservationResponse reservation =
                createReservation(1L, ReservationStatus.CONFIRMEE);

        Payment payment = new Payment();
        PaymentResponse response = new PaymentResponse();

        when(reservationService.getPaymentInfo(10L)).thenReturn(reservation);
        when(paymentRepository.existsByReservationIdAndStatut(
                10L, StatutPayment.PAYE)).thenReturn(false);
        when(paymentMapper.toEntity(request)).thenReturn(payment);
        when(paymentRepository.save(any(Payment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(paymentMapper.toResponse(payment)).thenReturn(response);

        PaymentResponse result = paymentService.pay(request);

        assertThat(result).isSameAs(response);
        assertThat(payment.getMontant()).isEqualByComparingTo("150.46");
        assertThat(payment.getStatut()).isEqualTo(StatutPayment.PAYE);

        verify(paymentRepository).save(payment);
    }

    @Test
    void shouldGetPaymentSuccessfully() {
        Payment payment = new Payment();
        payment.setReservationId(10L);

        PaymentResponse response = new PaymentResponse();

        when(paymentRepository.findById(1L)).thenReturn(Optional.of(payment));
        when(reservationService.getPaymentInfo(10L))
                .thenReturn(createReservation(1L, ReservationStatus.CONFIRMEE));
        when(paymentMapper.toResponse(payment)).thenReturn(response);

        PaymentResponse result = paymentService.getPayment(1L);

        assertThat(result).isSameAs(response);
    }

    // 3. Successful paginated payment history
    @Test
    void shouldGetMyPaymentsSuccessfully() {
        Payment payment = new Payment();
        payment.setReservationId(10L);

        PaymentResponse response = new PaymentResponse();
        PageRequest pageable = PageRequest.of(0, 5);

        when(reservationService.getReservationIdsByPassenger(1L))
                .thenReturn(List.of(10L));

        when(paymentRepository.findByReservationIdIn(List.of(10L), pageable))
                .thenReturn(new PageImpl<>(List.of(payment), pageable, 1));

        when(paymentMapper.toResponse(payment)).thenReturn(response);

        Page<PaymentResponse> result = paymentService.getMyPayments(pageable);

        assertThat(result.getContent()).containsExactly(response);
        assertThat(result.getTotalElements()).isEqualTo(1);
    }

    @Test
    void shouldRefundCancelledReservationSuccessfully() {
        Payment payment = new Payment();
        payment.setReservationId(10L);
        payment.setStatut(StatutPayment.PAYE);

        PaymentResponse response = new PaymentResponse();

        when(paymentRepository.findById(1L)).thenReturn(Optional.of(payment));
        when(reservationService.getPaymentInfo(10L))
                .thenReturn(createReservation(1L, ReservationStatus.ANNULEE));
        when(paymentRepository.save(payment)).thenReturn(payment);
        when(paymentMapper.toResponse(payment)).thenReturn(response);

        PaymentResponse result = paymentService.refund(1L);

        assertThat(payment.getStatut()).isEqualTo(StatutPayment.REMBOURSE);
        assertThat(result).isSameAs(response);
    }

    @Test
    void shouldRejectDuplicatePayment() {
        PaymentRequest request = new PaymentRequest(
                10L, ModePaiement.CARTE, "1234"
        );

        when(reservationService.getPaymentInfo(10L))
                .thenReturn(createReservation(1L, ReservationStatus.CONFIRMEE));
        when(paymentRepository.existsByReservationIdAndStatut(
                10L, StatutPayment.PAYE)).thenReturn(true);

        assertThatThrownBy(() -> paymentService.pay(request))
                .isInstanceOf(BusinessRuleException.class);

        verify(paymentRepository, never()).save(any());
    }

    @Test
    void shouldRejectPaymentForCancelledReservation() {
        PaymentRequest request = new PaymentRequest(
                10L, ModePaiement.CARTE, "1234"
        );

        when(reservationService.getPaymentInfo(10L))
                .thenReturn(createReservation(1L, ReservationStatus.ANNULEE));

        assertThatThrownBy(() -> paymentService.pay(request))
                .isInstanceOf(BusinessRuleException.class);

        verify(paymentRepository, never()).save(any());
    }

    // 7. Reject payment for nonexistent reservation
    @Test
    void shouldRejectPaymentForNonexistentReservation() {
        PaymentRequest request = new PaymentRequest(
                99L, ModePaiement.CARTE, "1234"
        );

        when(reservationService.getPaymentInfo(99L))
                .thenThrow(new ResourceNotFoundException("Reservation not found"));

        assertThatThrownBy(() -> paymentService.pay(request))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(paymentRepository, never()).save(any());
    }

    @Test
    void shouldRejectPaymentByNonOwner() {
        PaymentRequest request = new PaymentRequest(
                10L, ModePaiement.CARTE, "1234"
        );

        when(reservationService.getPaymentInfo(10L))
                .thenReturn(createReservation(2L, ReservationStatus.CONFIRMEE));

        assertThatThrownBy(() -> paymentService.pay(request))
                .isInstanceOf(ForbiddenActionException.class);

        verify(paymentRepository, never()).save(any());
    }

    @Test
    void shouldRejectPaymentByConductor() {
        when(user.getRole()).thenReturn(Role.CONDUCTEUR);

        PaymentRequest request = new PaymentRequest(
                10L, ModePaiement.CARTE, "1234"
        );
        when(reservationService.getPaymentInfo(10L))
                .thenReturn(createReservation(1L, ReservationStatus.CONFIRMEE));
        when(paymentRepository.existsByReservationIdAndStatut(
                10L, StatutPayment.PAYE)).thenReturn(false);

        assertThatThrownBy(() -> paymentService.pay(request))
                .isInstanceOf(ForbiddenActionException.class);

        verify(reservationService).getPaymentInfo(10L);
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void shouldRejectRefundForConfirmedReservation() {
        Payment payment = new Payment();
        payment.setReservationId(10L);
        payment.setStatut(StatutPayment.PAYE);

        when(paymentRepository.findById(1L)).thenReturn(Optional.of(payment));
        when(reservationService.getPaymentInfo(10L))
                .thenReturn(createReservation(1L, ReservationStatus.CONFIRMEE));

        assertThatThrownBy(() -> paymentService.refund(1L))
                .isInstanceOf(BusinessRuleException.class);

        verify(paymentRepository, never()).save(any());
    }

    @Test
    void shouldRejectRefundForNonPaidPayment() {
        Payment payment = new Payment();
        payment.setReservationId(10L);
        payment.setStatut(StatutPayment.REMBOURSE);

        when(paymentRepository.findById(1L)).thenReturn(Optional.of(payment));
        when(reservationService.getPaymentInfo(10L))
                .thenReturn(createReservation(1L, ReservationStatus.ANNULEE));

        assertThatThrownBy(() -> paymentService.refund(1L))
                .isInstanceOf(BusinessRuleException.class);

        verify(paymentRepository, never()).save(any());
    }
}