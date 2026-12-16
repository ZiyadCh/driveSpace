package ma.youcode.driveSpace.payment;

import java.util.List;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface PaymentMapper {

  @Mapping(target = "id", ignore = true)
  @Mapping(target = "montant", ignore = true)
  @Mapping(target = "statut", ignore = true)
  @Mapping(target = "date", ignore = true)
  Payment toEntity(PaymentRequest request);

  PaymentResponse toResponse(Payment payment);

  List<PaymentResponse> toResponseList(List<Payment> payments);
}
