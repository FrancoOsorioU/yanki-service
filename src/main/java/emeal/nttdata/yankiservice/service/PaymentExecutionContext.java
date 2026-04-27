package emeal.nttdata.yankiservice.service;

import emeal.nttdata.yankiservice.document.YankiDocument;
import emeal.nttdata.yankiservice.model.YankiPaymentRequest;

import java.time.OffsetDateTime;

public record PaymentExecutionContext(
        YankiDocument source,
        YankiDocument target,
        YankiPaymentRequest request,
        OffsetDateTime timestamp
) {
}
