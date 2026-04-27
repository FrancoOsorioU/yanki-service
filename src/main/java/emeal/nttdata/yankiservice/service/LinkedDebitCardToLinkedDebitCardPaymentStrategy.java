package emeal.nttdata.yankiservice.service;

import emeal.nttdata.yankiservice.document.YankiDocument;
import emeal.nttdata.yankiservice.dto.enumType.DestinationType;
import emeal.nttdata.yankiservice.dto.enumType.FundingSourceType;
import emeal.nttdata.yankiservice.model.YankiPaymentResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class LinkedDebitCardToLinkedDebitCardPaymentStrategy implements PaymentRouteStrategy {

    private final PaymentRouteSupportService supportService;

    @Override
    public FundingSourceType getFundingSourceType() {
        return FundingSourceType.LINKED_DEBIT_CARD;
    }

    @Override
    public DestinationType getDestinationType() {
        return DestinationType.LINKED_DEBIT_CARD;
    }

    @Override
    public Mono<YankiPaymentResponse> process(PaymentExecutionContext context) {
        YankiDocument source = context.source();
        YankiDocument target = context.target();

        return supportService.debitSourceLinkedDebitCard(source, context.request())
                .flatMap(debitResponse ->
                        supportService.creditTargetLinkedDebitCard(target, context.request())
                                .flatMap(creditResponse ->
                                        supportService.saveYankiMovementAndPublishTransaction(
                                                source,
                                                target,
                                                context.request(),
                                                "LINKED_DEBIT_CARD",
                                                "LINKED_DEBIT_CARD",
                                                context.timestamp()
                                        ).thenReturn(
                                                supportService.buildPaymentResponse(
                                                        debitResponse.getLinkedAccountId(),
                                                        source,
                                                        target,
                                                        context.request().getAmount(),
                                                        "SUCCESS",
                                                        context.timestamp()
                                                )
                                        )
                                )
                                .onErrorResume(error ->
                                        supportService.reverseDebitToSource(source, context.request())
                                                .then(Mono.error(error))
                                )
                );
    }
}
