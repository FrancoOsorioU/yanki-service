package emeal.nttdata.yankiservice.service;

import emeal.nttdata.yankiservice.document.YankiDocument;
import emeal.nttdata.yankiservice.dto.enumType.DestinationType;
import emeal.nttdata.yankiservice.dto.enumType.FundingSourceType;
import emeal.nttdata.yankiservice.exception.BusinessRuleException;
import emeal.nttdata.yankiservice.model.YankiPaymentRequest;
import emeal.nttdata.yankiservice.model.YankiPaymentResponse;
import emeal.nttdata.yankiservice.repository.YankiWalletRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.adapter.rxjava.RxJava3Adapter;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentOrchestratorTest {

    @Mock
    private YankiWalletRepository repository;

    @Mock
    private WalletValidationService walletValidationService;

    @Mock
    private PaymentRouteStrategy paymentRouteStrategy;

    @Test
    void sendPayment_shouldProcessSuccessfulBalanceToBalancePayment() {
        YankiDocument source = wallet("source", "999111222", 100.0, false);
        YankiDocument target = wallet("target", "999333444", 20.0, false);
        YankiPaymentRequest request = new YankiPaymentRequest("999111222", "999333444", 25.0);
        YankiPaymentResponse response = new YankiPaymentResponse().status("SUCCESS");
        PaymentOrchestrator orchestrator = new PaymentOrchestrator(
                repository,
                walletValidationService,
                List.of(paymentRouteStrategy)
        );

        when(repository.findByPhoneNumber("999111222")).thenReturn(Mono.just(source));
        when(repository.findByPhoneNumber("999333444")).thenReturn(Mono.just(target));
        when(paymentRouteStrategy.supports(FundingSourceType.YANKI_BALANCE, DestinationType.YANKI_BALANCE))
                .thenReturn(true);
        when(paymentRouteStrategy.process(any())).thenReturn(Mono.just(response));

        StepVerifier.create(RxJava3Adapter.singleToMono(orchestrator.sendPayment(request)))
                .expectNext(response)
                .verifyComplete();

        verify(walletValidationService).validatePaymentRequest(source, target, request);
        verify(paymentRouteStrategy).process(any());
    }

    @Test
    void sendPayment_shouldFailWhenSourceWalletDoesNotExist() {
        YankiPaymentRequest request = new YankiPaymentRequest("999111222", "999333444", 25.0);
        PaymentOrchestrator orchestrator = new PaymentOrchestrator(
                repository,
                walletValidationService,
                List.of(paymentRouteStrategy)
        );

        when(repository.findByPhoneNumber("999111222")).thenReturn(Mono.empty());
        when(repository.findByPhoneNumber("999333444")).thenReturn(Mono.just(wallet("target", "999333444", 20.0, false)));

        StepVerifier.create(RxJava3Adapter.singleToMono(orchestrator.sendPayment(request)))
                .expectError(BusinessRuleException.class)
                .verify();

        verify(repository).findByPhoneNumber("999111222");
    }

    @Test
    void sendPayment_shouldFailWhenSourceHasNoBalanceAndNoLinkedDebitCard() {
        YankiDocument source = wallet("source", "999111222", 10.0, false);
        YankiDocument target = wallet("target", "999333444", 20.0, false);
        YankiPaymentRequest request = new YankiPaymentRequest("999111222", "999333444", 25.0);
        PaymentOrchestrator orchestrator = new PaymentOrchestrator(
                repository,
                walletValidationService,
                List.of(paymentRouteStrategy)
        );

        when(repository.findByPhoneNumber("999111222")).thenReturn(Mono.just(source));
        when(repository.findByPhoneNumber("999333444")).thenReturn(Mono.just(target));

        StepVerifier.create(RxJava3Adapter.singleToMono(orchestrator.sendPayment(request)))
                .expectError(BusinessRuleException.class)
                .verify();

        verify(walletValidationService).validatePaymentRequest(source, target, request);
    }

    @Test
    void sendPayment_shouldFailWhenRouteIsUnsupported() {
        YankiDocument source = wallet("source", "999111222", 10.0, true);
        YankiDocument target = wallet("target", "999333444", 20.0, true);
        YankiPaymentRequest request = new YankiPaymentRequest("999111222", "999333444", 25.0);
        PaymentOrchestrator orchestrator = new PaymentOrchestrator(
                repository,
                walletValidationService,
                List.of(paymentRouteStrategy)
        );

        when(repository.findByPhoneNumber("999111222")).thenReturn(Mono.just(source));
        when(repository.findByPhoneNumber("999333444")).thenReturn(Mono.just(target));
        when(paymentRouteStrategy.supports(FundingSourceType.LINKED_DEBIT_CARD, DestinationType.LINKED_DEBIT_CARD))
                .thenReturn(false);

        StepVerifier.create(RxJava3Adapter.singleToMono(orchestrator.sendPayment(request)))
                .expectError(BusinessRuleException.class)
                .verify();
    }

    private YankiDocument wallet(String id, String phoneNumber, Double balance, boolean linkedToDebitCard) {
        return YankiDocument.builder()
                .id(id)
                .phoneNumber(phoneNumber)
                .balance(balance)
                .status("ACTIVE")
                .linkedToDebitCard(linkedToDebitCard)
                .build();
    }
}
