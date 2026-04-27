package emeal.nttdata.yankiservice.service;

import emeal.nttdata.yankiservice.document.YankiDocument;
import emeal.nttdata.yankiservice.dto.LinkedDebitCardOperationResponseEvent;
import emeal.nttdata.yankiservice.dto.YankiPaymentCompletedEvent;
import emeal.nttdata.yankiservice.exception.BusinessRuleException;
import emeal.nttdata.yankiservice.mapper.YankiMapper;
import emeal.nttdata.yankiservice.model.YankiPaymentRequest;
import emeal.nttdata.yankiservice.model.YankiPaymentResponse;
import emeal.nttdata.yankiservice.port.out.LinkedDebitCardOperationPort;
import emeal.nttdata.yankiservice.port.out.YankiPaymentEventPort;
import emeal.nttdata.yankiservice.repository.YankiWalletRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.ReactiveMongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.OffsetDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentRouteSupportServiceTest {

    @Mock
    private YankiWalletRepository repository;

    @Mock
    private YankiMapper mapper;

    @Mock
    private YankiPaymentEventPort yankiPaymentEventPort;

    @Mock
    private LinkedDebitCardOperationPort linkedDebitCardOperationPort;

    @Mock
    private ReactiveMongoTemplate mongoTemplate;

    @InjectMocks
    private PaymentRouteSupportService service;

    @Test
    void debitYankiBalance_shouldReturnUpdatedWallet() {
        YankiDocument wallet = wallet("wallet-1", 75.0);

        when(mongoTemplate.findAndModify(any(Query.class), any(Update.class), any(FindAndModifyOptions.class), eq(YankiDocument.class)))
                .thenReturn(Mono.just(wallet));

        StepVerifier.create(service.debitYankiBalance(wallet("wallet-1", 100.0), 25.0))
                .expectNext(wallet)
                .verifyComplete();

        verify(mongoTemplate).findAndModify(any(Query.class), any(Update.class), any(FindAndModifyOptions.class), eq(YankiDocument.class));
    }

    @Test
    void debitYankiBalance_shouldFailWhenBalanceIsInsufficient() {
        when(mongoTemplate.findAndModify(any(Query.class), any(Update.class), any(FindAndModifyOptions.class), eq(YankiDocument.class)))
                .thenReturn(Mono.empty());

        StepVerifier.create(service.debitYankiBalance(wallet("wallet-1", 10.0), 25.0))
                .expectError(BusinessRuleException.class)
                .verify();
    }

    @Test
    void debitSourceLinkedDebitCard_shouldFailWhenProviderRejectsOperation() {
        LinkedDebitCardOperationResponseEvent response = LinkedDebitCardOperationResponseEvent.builder()
                .success(Boolean.FALSE)
                .message("Insufficient funds")
                .build();

        when(linkedDebitCardOperationPort.execute(any())).thenReturn(Mono.just(response));

        StepVerifier.create(service.debitSourceLinkedDebitCard(wallet("wallet-1", 0.0), paymentRequest()))
                .expectError(BusinessRuleException.class)
                .verify();

        verify(linkedDebitCardOperationPort).execute(any());
    }

    @Test
    void saveYankiMovementAndPublishTransaction_shouldWaitForPublishCompletion() {
        YankiDocument source = wallet("wallet-1", 75.0);
        YankiDocument target = wallet("wallet-2", 125.0);
        YankiPaymentCompletedEvent event = YankiPaymentCompletedEvent.builder().productId("wallet-1").build();

        when(mapper.toPaymentCompletedEvent(source, target, paymentRequest(), FIXED_TIME, "YANKI_BALANCE", "YANKI_BALANCE"))
                .thenReturn(event);
        when(yankiPaymentEventPort.publish(event)).thenReturn(Mono.empty());

        StepVerifier.create(service.saveYankiMovementAndPublishTransaction(
                        source,
                        target,
                        paymentRequest(),
                        "YANKI_BALANCE",
                        "YANKI_BALANCE",
                        FIXED_TIME
                ))
                .verifyComplete();

        verify(mapper).toPaymentCompletedEvent(source, target, paymentRequest(), FIXED_TIME, "YANKI_BALANCE", "YANKI_BALANCE");
        verify(yankiPaymentEventPort).publish(event);
    }

    @Test
    void buildPaymentResponse_shouldDelegateToMapper() {
        YankiDocument source = wallet("wallet-1", 75.0);
        YankiDocument target = wallet("wallet-2", 125.0);
        YankiPaymentResponse response = new YankiPaymentResponse().status("SUCCESS");

        when(mapper.toPaymentResponse("tx-1", source, target, 25.0, "SUCCESS", FIXED_TIME)).thenReturn(response);

        YankiPaymentResponse result = service.buildPaymentResponse("tx-1", source, target, 25.0, "SUCCESS", FIXED_TIME);

        verify(mapper).toPaymentResponse("tx-1", source, target, 25.0, "SUCCESS", FIXED_TIME);
        org.junit.jupiter.api.Assertions.assertSame(response, result);
    }

    private YankiDocument wallet(String id, Double balance) {
        return YankiDocument.builder()
                .id(id)
                .documentNumber("12345678")
                .linkedDebitCardNumber("4500123412341234")
                .balance(balance)
                .build();
    }

    private YankiPaymentRequest paymentRequest() {
        return new YankiPaymentRequest("999111222", "999333444", 25.0);
    }

    private static final OffsetDateTime FIXED_TIME = OffsetDateTime.parse("2026-04-26T10:00:00Z");
}
