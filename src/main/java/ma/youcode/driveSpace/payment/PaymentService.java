package ma.youcode.driveSpace.payment;

import org.springframework.data.domain.Page;

import java.awt.print.Pageable;

public interface PaymentService {

    PaymentResponse pay(PaymentRequest request);

    PaymentResponse getPayment(PaymentRequest request);

    Page<PaymentResponse> getMyPayments(Pageable pageable);

    PaymentResponse refund(Long paymentId);


}
