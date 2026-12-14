package ma.youcode.driveSpace.payment;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "payments")
@Getter
@Setter
@NoArgsConstructor
public class Payment {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "reservation_id", nullable = false)
  private Long reservationId;

  @Column(nullable = false, precision = 10, scale = 2)
  private BigDecimal montant;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private ModePaiement mode;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private StatutPaiement statut;

  @Column(name = "card_last_four_digits", length = 4)
  private String cardLastFourDigits;

  @Column(nullable = false)
  private LocalDateTime date = LocalDateTime.now();
}
