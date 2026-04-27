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
public class LinkedDebitCardToYankiBalancePaymentStrategy implements PaymentRouteStrategy {

    private final PaymentRouteSupportService supportService;

    @Override
    public FundingSourceType getFundingSourceType() {
        return FundingSourceType.LINKED_DEBIT_CARD;
    }

    @Override
    public DestinationType getDestinationType() {
        return DestinationType.YANKI_BALANCE;
    }

    @Override
    public Mono<YankiPaymentResponse> process(PaymentExecutionContext context) {
        YankiDocument source = context.source();

        return supportService.debitSourceLinkedDebitCard(source, context.request())
                .flatMap(debitResponse ->
                        supportService.creditYankiBalance(context.target(), context.request().getAmount())
                                .flatMap(savedTarget ->
                                        supportService.saveYankiMovementAndPublishTransaction(
                                                source,
                                                savedTarget,
                                                context.request(),
                                                "LINKED_DEBIT_CARD",
                                                "YANKI_BALANCE",
                                                context.timestamp()
                                        ).thenReturn(
                                                supportService.buildPaymentResponse(
                                                        debitResponse.getLinkedAccountId(),
                                                        source,
                                                        savedTarget,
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
