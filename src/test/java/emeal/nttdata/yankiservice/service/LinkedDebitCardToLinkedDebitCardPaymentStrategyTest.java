package emeal.nttdata.yankiservice.service;

import emeal.nttdata.yankiservice.document.YankiDocument;
import emeal.nttdata.yankiservice.dto.LinkedDebitCardOperationResponseEvent;
import emeal.nttdata.yankiservice.model.YankiPaymentRequest;
import emeal.nttdata.yankiservice.model.YankiPaymentResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.OffsetDateTime;

import static org.mockito.Mockito.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LinkedDebitCardToLinkedDebitCardPaymentStrategyTest {

    @Mock
    private PaymentRouteSupportService supportService;

    @InjectMocks
    private LinkedDebitCardToLinkedDebitCardPaymentStrategy strategy;

    @Test
    void strategyMetadata_shouldMatchRoute() {
        org.junit.jupiter.api.Assertions.assertEquals(
                emeal.nttdata.yankiservice.dto.enumType.FundingSourceType.LINKED_DEBIT_CARD,
                strategy.getFundingSourceType()
        );
        org.junit.jupiter.api.Assertions.assertEquals(
                emeal.nttdata.yankiservice.dto.enumType.DestinationType.LINKED_DEBIT_CARD,
                strategy.getDestinationType()
        );
    }

    @Test
    void process_shouldReturnSuccessResponse() {
        YankiDocument source = wallet("wallet-1", "999111222");
        YankiDocument target = wallet("wallet-2", "999333444");
        YankiPaymentRequest request = new YankiPaymentRequest("999111222", "999333444", 25.0);
        LinkedDebitCardOperationResponseEvent debitResponse = LinkedDebitCardOperationResponseEvent.builder()
                .linkedAccountId("account-1")
                .success(Boolean.TRUE)
                .build();
        LinkedDebitCardOperationResponseEvent creditResponse = LinkedDebitCardOperationResponseEvent.builder()
                .linkedAccountId("account-2")
                .success(Boolean.TRUE)
                .build();
        YankiPaymentResponse response = new YankiPaymentResponse().status("SUCCESS");
        PaymentExecutionContext context = new PaymentExecutionContext(source, target, request, FIXED_TIME);

        when(supportService.debitSourceLinkedDebitCard(source, request)).thenReturn(Mono.just(debitResponse));
        when(supportService.creditTargetLinkedDebitCard(target, request)).thenReturn(Mono.just(creditResponse));
        when(supportService.saveYankiMovementAndPublishTransaction(source, target, request, "LINKED_DEBIT_CARD", "LINKED_DEBIT_CARD", FIXED_TIME))
                .thenReturn(Mono.empty());
        when(supportService.buildPaymentResponse("account-1", source, target, 25.0, "SUCCESS", FIXED_TIME)).thenReturn(response);

        StepVerifier.create(strategy.process(context))
                .expectNext(response)
                .verifyComplete();

        verify(supportService, never()).reverseDebitToSource(any(), any());
    }

    @Test
    void process_shouldReverseDebitWhenTargetCreditFails() {
        YankiDocument source = wallet("wallet-1", "999111222");
        YankiDocument target = wallet("wallet-2", "999333444");
        YankiPaymentRequest request = new YankiPaymentRequest("999111222", "999333444", 25.0);
        LinkedDebitCardOperationResponseEvent debitResponse = LinkedDebitCardOperationResponseEvent.builder()
                .linkedAccountId("account-1")
                .success(Boolean.TRUE)
                .build();
        RuntimeException failure = new RuntimeException("target credit failed");
        PaymentExecutionContext context = new PaymentExecutionContext(source, target, request, FIXED_TIME);

        when(supportService.debitSourceLinkedDebitCard(source, request)).thenReturn(Mono.just(debitResponse));
        when(supportService.creditTargetLinkedDebitCard(target, request)).thenReturn(Mono.error(failure));
        when(supportService.reverseDebitToSource(source, request)).thenReturn(Mono.empty());

        StepVerifier.create(strategy.process(context))
                .expectErrorMatches(error -> error == failure)
                .verify();

        verify(supportService).reverseDebitToSource(source, request);
        verify(supportService, never()).buildPaymentResponse(any(), any(), any(), any(), any(), any());
    }

    private YankiDocument wallet(String id, String phoneNumber) {
        return YankiDocument.builder()
                .id(id)
                .phoneNumber(phoneNumber)
                .build();
    }

    private static final OffsetDateTime FIXED_TIME = OffsetDateTime.parse("2026-04-26T10:00:00Z");
}
