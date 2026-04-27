package emeal.nttdata.yankiservice.service;

import emeal.nttdata.yankiservice.document.YankiDocument;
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
class YankiBalanceToYankiBalancePaymentStrategyTest {

    @Mock
    private PaymentRouteSupportService supportService;

    @InjectMocks
    private YankiBalanceToYankiBalancePaymentStrategy strategy;

    @Test
    void strategyMetadata_shouldMatchRoute() {
        org.junit.jupiter.api.Assertions.assertEquals(
                emeal.nttdata.yankiservice.dto.enumType.FundingSourceType.YANKI_BALANCE,
                strategy.getFundingSourceType()
        );
        org.junit.jupiter.api.Assertions.assertEquals(
                emeal.nttdata.yankiservice.dto.enumType.DestinationType.YANKI_BALANCE,
                strategy.getDestinationType()
        );
    }

    @Test
    void process_shouldReturnSuccessResponse() {
        YankiDocument source = wallet("wallet-1", "999111222", 75.0);
        YankiDocument target = wallet("wallet-2", "999333444", 125.0);
        YankiPaymentRequest request = new YankiPaymentRequest("999111222", "999333444", 25.0);
        YankiPaymentResponse response = new YankiPaymentResponse().status("SUCCESS");
        PaymentExecutionContext context = new PaymentExecutionContext(source, target, request, FIXED_TIME);

        when(supportService.debitYankiBalance(source, 25.0)).thenReturn(Mono.just(source));
        when(supportService.creditYankiBalance(target, 25.0)).thenReturn(Mono.just(target));
        when(supportService.saveYankiMovementAndPublishTransaction(source, target, request, "YANKI_BALANCE", "YANKI_BALANCE", FIXED_TIME))
                .thenReturn(Mono.empty());
        when(supportService.buildPaymentResponse(null, source, target, 25.0, "SUCCESS", FIXED_TIME)).thenReturn(response);

        StepVerifier.create(strategy.process(context))
                .expectNext(response)
                .verifyComplete();

        verify(supportService, never()).compensateYankiBalance(any(), any());
    }

    @Test
    void process_shouldCompensateWhenCreditFails() {
        YankiDocument source = wallet("wallet-1", "999111222", 75.0);
        YankiDocument target = wallet("wallet-2", "999333444", 125.0);
        YankiPaymentRequest request = new YankiPaymentRequest("999111222", "999333444", 25.0);
        RuntimeException failure = new RuntimeException("credit failed");
        PaymentExecutionContext context = new PaymentExecutionContext(source, target, request, FIXED_TIME);

        when(supportService.debitYankiBalance(source, 25.0)).thenReturn(Mono.just(source));
        when(supportService.creditYankiBalance(target, 25.0)).thenReturn(Mono.error(failure));
        when(supportService.compensateYankiBalance(source, 25.0)).thenReturn(Mono.just(source));

        StepVerifier.create(strategy.process(context))
                .expectErrorMatches(error -> error == failure)
                .verify();

        verify(supportService).compensateYankiBalance(source, 25.0);
        verify(supportService, never()).buildPaymentResponse(any(), any(), any(), any(), any(), any());
    }

    private YankiDocument wallet(String id, String phoneNumber, Double balance) {
        return YankiDocument.builder()
                .id(id)
                .phoneNumber(phoneNumber)
                .balance(balance)
                .build();
    }

    private static final OffsetDateTime FIXED_TIME = OffsetDateTime.parse("2026-04-26T10:00:00Z");
}
