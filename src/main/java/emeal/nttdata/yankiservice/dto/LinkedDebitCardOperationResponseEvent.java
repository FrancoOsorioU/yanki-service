package emeal.nttdata.yankiservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LinkedDebitCardOperationResponseEvent {
    private String correlationId;
    private Boolean success;
    private String message;
    private String debitCardNumber;
    private String linkedAccountId;
    private Double resultingBalance;
}
