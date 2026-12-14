package ma.youcode.driveSpace.payment;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PaymentResponse {

    private Long id;
    private Long reservationId;
    private BigDecimal montant;
    private ModePaiement mode;
    private StatutPaiement statut;
    private String cardLastFourDigits;
    private LocalDateTime date;
}
