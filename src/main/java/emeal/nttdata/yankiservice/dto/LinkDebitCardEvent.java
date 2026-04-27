package emeal.nttdata.yankiservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LinkDebitCardEvent {
    private String correlationId;
    private String walletId;
    private String debitCardNumber;
    private String documentNumber;
    private Boolean flagPay;
    private Double amount;
}
