package emeal.nttdata.yankiservice.service;

import emeal.nttdata.yankiservice.dto.enumType.DestinationType;
import emeal.nttdata.yankiservice.dto.enumType.FundingSourceType;
import emeal.nttdata.yankiservice.model.YankiPaymentResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class YankiBalanceToYankiBalancePaymentStrategy implements PaymentRouteStrategy {

    private final PaymentRouteSupportService supportService;

    @Override
    public FundingSourceType getFundingSourceType() {
        return FundingSourceType.YANKI_BALANCE;
    }

    @Override
    public DestinationType getDestinationType() {
        return DestinationType.YANKI_BALANCE;
    }

    @Override
    public Mono<YankiPaymentResponse> process(PaymentExecutionContext context) {
        return supportService.debitYankiBalance(context.source(), context.request().getAmount())
                .flatMap(savedSource ->
                        supportService.creditYankiBalance(context.target(), context.request().getAmount())
                                .flatMap(savedTarget ->
                                        supportService.saveYankiMovementAndPublishTransaction(
                                                savedSource,
                                                savedTarget,
                                                context.request(),
                                                "YANKI_BALANCE",
                                                "YANKI_BALANCE",
                                                context.timestamp()
                                        ).thenReturn(
                                                supportService.buildPaymentResponse(
                                                        null,
                                                        savedSource,
                                                        savedTarget,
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
