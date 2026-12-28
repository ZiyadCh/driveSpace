package ma.youcode.driveSpace.payment;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface PaymentService {

    PaymentResponse pay(PaymentRequest request, Long passengerId);

    PaymentResponse findByIdForPassenger(Long paymentId, Long passengerId);

    Page<PaymentResponse> findMyPayments(Long passengerId, Pageable pageable);

    PaymentResponse refund(Long paymentId, Long passengerId);
}
