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
public class YankiBalanceToLinkedDebitCardPaymentStrategy implements PaymentRouteStrategy {

    private final PaymentRouteSupportService supportService;

    @Override
    public FundingSourceType getFundingSourceType() {
        return FundingSourceType.YANKI_BALANCE;
    }

    @Override
    public DestinationType getDestinationType() {
        return DestinationType.LINKED_DEBIT_CARD;
    }

    @Override
    public Mono<YankiPaymentResponse> process(PaymentExecutionContext context) {
        YankiDocument target = context.target();

        return supportService.debitYankiBalance(context.source(), context.request().getAmount())
                .flatMap(savedSource ->
                        supportService.creditTargetLinkedDebitCard(target, context.request())
                                .flatMap(creditResponse ->
                                        supportService.saveYankiMovementAndPublishTransaction(
                                                savedSource,
                                                target,
                                                context.request(),
                                                "YANKI_BALANCE",
                                                "LINKED_DEBIT_CARD",
                                                context.timestamp()
                                        ).thenReturn(
                                                supportService.buildPaymentResponse(
                                                        creditResponse.getLinkedAccountId(),
                                                        savedSource,
                                                        target,
                                                        context.request().getAmount(),
                                                        "SUCCESS",
                                                        context.timestamp()
                                                )
                                        )
                                )
                                .onErrorResume(error ->
                                        supportService.compensateYankiBalance(savedSource, context.request().getAmount())
                                                .then(Mono.error(error))
                                )
                );
    }
}
