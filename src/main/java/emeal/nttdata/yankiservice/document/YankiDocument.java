package emeal.nttdata.yankiservice.document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "yanki_wallet")
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
public class YankiDocument {
    @Id
    private String id;

    private String documentType;
    private String documentNumber;

    @Indexed(unique = true)
    private String phoneNumber;

    @Indexed(unique = true)
    private String imei;

    @Indexed(unique = true)
    private String email;

    private Double balance;
    private String status;

    private Boolean linkedToDebitCard;
    private String linkedDebitCardNumber;
    private String linkedAccountId;

    private Instant createdAt;
}
