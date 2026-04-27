package emeal.nttdata.yankiservice.service;

import emeal.nttdata.yankiservice.document.YankiDocument;
import emeal.nttdata.yankiservice.dto.LinkedDebitCardOperationEvent;
import emeal.nttdata.yankiservice.dto.LinkedDebitCardOperationResponseEvent;
import emeal.nttdata.yankiservice.dto.YankiPaymentCompletedEvent;
import emeal.nttdata.yankiservice.dto.enumType.LinkedAccountOperationType;
import emeal.nttdata.yankiservice.exception.BusinessRuleException;
import emeal.nttdata.yankiservice.mapper.YankiMapper;
import emeal.nttdata.yankiservice.model.YankiPaymentRequest;
import emeal.nttdata.yankiservice.model.YankiPaymentResponse;
import emeal.nttdata.yankiservice.port.out.LinkedDebitCardOperationPort;
import emeal.nttdata.yankiservice.port.out.YankiPaymentEventPort;
import emeal.nttdata.yankiservice.repository.YankiWalletRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.data.mongodb.core.ReactiveMongoTemplate;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class PaymentRouteSupportService {

    private final YankiWalletRepository repository;
    private final YankiMapper mapper;
    private final YankiPaymentEventPort yankiPaymentEventPort;
    private final LinkedDebitCardOperationPort linkedDebitCardOperationPort;
    private final ReactiveMongoTemplate mongoTemplate;

    public Mono<YankiDocument> saveWallet(YankiDocument wallet) {
        return repository.save(wallet);
    }

    public Mono<YankiDocument> debitYankiBalance(YankiDocument source, Double amount) {
        Query query = Query.query(Criteria.where("_id").is(source.getId()).and("balance").gte(amount));
        Update update = new Update().inc("balance", -amount);

        return mongoTemplate.findAndModify(
                        query,
                        update,
                        FindAndModifyOptions.options().returnNew(true),
                        YankiDocument.class
                )
                .switchIfEmpty(Mono.error(new BusinessRuleException("Insufficient balance and no linked debit card")));
    }

    public Mono<YankiDocument> creditYankiBalance(YankiDocument target, Double amount) {
        Query query = Query.query(Criteria.where("_id").is(target.getId()));
        Update update = new Update().inc("balance", amount);

        return mongoTemplate.findAndModify(
                        query,
                        update,
                        FindAndModifyOptions.options().returnNew(true),
                        YankiDocument.class
                )
                .switchIfEmpty(Mono.error(new BusinessRuleException("Target wallet not found")));
    }

    public Mono<YankiDocument> compensateYankiBalance(YankiDocument source, Double amount) {
        return creditYankiBalance(source, amount);
    }

    public Mono<LinkedDebitCardOperationResponseEvent> debitSourceLinkedDebitCard(
            YankiDocument source,
            YankiPaymentRequest request) {

        String correlationId = UUID.randomUUID().toString();

        LinkedDebitCardOperationEvent event = LinkedDebitCardOperationEvent.builder()
                .correlationId(correlationId)
                .operationType(LinkedAccountOperationType.DEBIT)
                .debitCardNumber(source.getLinkedDebitCardNumber())
                .documentNumber(source.getDocumentNumber())
                .amount(request.getAmount())
                .paymentOperationId(UUID.randomUUID().toString())
                .build();

        return linkedDebitCardOperationPort.execute(event)
                .timeout(Duration.ofSeconds(5))
                .flatMap(response -> {
                    if (!Boolean.TRUE.equals(response.getSuccess())) {
                        return Mono.error(new BusinessRuleException(
                                "Debit failed: " + response.getMessage()
                        ));
                    }
                    return Mono.just(response);
                });
    }

    public Mono<LinkedDebitCardOperationResponseEvent> creditTargetLinkedDebitCard(
            YankiDocument target,
            YankiPaymentRequest request) {

        String correlationId = UUID.randomUUID().toString();

        LinkedDebitCardOperationEvent event = LinkedDebitCardOperationEvent.builder()
                .correlationId(correlationId)
                .operationType(LinkedAccountOperationType.CREDIT)
                .debitCardNumber(target.getLinkedDebitCardNumber())
                .documentNumber(target.getDocumentNumber())
                .amount(request.getAmount())
                .paymentOperationId(UUID.randomUUID().toString())
                .build();

        return linkedDebitCardOperationPort.execute(event)
                .timeout(Duration.ofSeconds(5))
                .flatMap(response -> {
                    if (!Boolean.TRUE.equals(response.getSuccess())) {
                        return Mono.error(new BusinessRuleException(
                                "Credit failed: " + response.getMessage()
                        ));
                    }
                    return Mono.just(response);
                });
    }

    public Mono<Void> reverseDebitToSource(YankiDocument source, YankiPaymentRequest request) {
        String correlationId = UUID.randomUUID().toString();

        LinkedDebitCardOperationEvent event = LinkedDebitCardOperationEvent.builder()
                .correlationId(correlationId)
                .operationType(LinkedAccountOperationType.REVERSE_DEBIT)
                .debitCardNumber(source.getLinkedDebitCardNumber())
                .documentNumber(source.getDocumentNumber())
                .amount(request.getAmount())
                .paymentOperationId(UUID.randomUUID().toString())
                .build();

        return linkedDebitCardOperationPort.execute(event)
                .timeout(Duration.ofSeconds(5))
                .then();
    }

    public Mono<Void> saveYankiMovementAndPublishTransaction(
            YankiDocument source,
            YankiDocument target,
            YankiPaymentRequest request,
            String fundingSource,
            String destinationType,
            OffsetDateTime timestamp) {

        YankiPaymentCompletedEvent event = mapper.toPaymentCompletedEvent(
                source, target, request, timestamp, fundingSource, destinationType
        );

        log.info(
                "Publishing Yanki payment event: sourcePhoneNumber={}, targetPhoneNumber={}, amount={}, "
                        + "productId={}, productType={}, transactionType={}, targetProductId={}, "
                        + "fundingSource={}, destinationType={}",
                source.getPhoneNumber(),
                target.getPhoneNumber(),
                request.getAmount(),
                event.getProductId(),
                event.getProductType(),
                event.getTransactionType(),
                event.getTargetProductId(),
                event.getFundingSource(),
                event.getDestinationType()
        );

        return yankiPaymentEventPort.publish(event);
    }

    public YankiPaymentResponse buildPaymentResponse(
            String transactionId,
            YankiDocument source,
            YankiDocument target,
            Double amount,
            String status,
            OffsetDateTime timestamp) {
        return mapper.toPaymentResponse(transactionId, source, target, amount, status, timestamp);
    }
}
