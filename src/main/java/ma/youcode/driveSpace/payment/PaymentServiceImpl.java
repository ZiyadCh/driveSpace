package ma.youcode.driveSpace.payment;


import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

@Service
@Transactional
public class PaymentServiceImpl implements PaymentService {


    private final PaymentRequest paymentRequest ;
    private final PaymentResponse paymentResponse;
    private final PaymentRepository paymentRepository;

    public PaymentServiceImpl(PaymentRequest paymentRequest, PaymentResponse paymentResponse, PaymentRepository paymentRepository) {
        this.paymentRequest = paymentRequest;
        this.paymentResponse = paymentResponse;
        this.paymentRepository = paymentRepository;
    }
}
