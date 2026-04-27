package emeal.nttdata.yankiservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class YankiPaymentCompletedEvent {
    private String customerId;
    private String productId;
    private String productType;
    private String transactionType;
    private Double amount;
    private Double commission;
    private String description;
    private String targetProductId;
    private String targetProductType;
    private String accountNumber;
    private String targetAccountNumber;
    private String fundingSource;
    private String destinationType;
    private OffsetDateTime createdAt;
}
