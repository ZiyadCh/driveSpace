package ma.youcode.driveSpace.payment;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface PaymentService {

    PaymentResponse pay(PaymentRequest request);

    PaymentResponse getPayment(Long id);

    Page<PaymentResponse> getMyPayments(Pageable pageable);

    PaymentResponse refund(Long paymentId);


}
