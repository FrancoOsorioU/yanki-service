package emeal.nttdata.yankiservice.service;

import emeal.nttdata.yankiservice.dto.enumType.DestinationType;
import emeal.nttdata.yankiservice.dto.enumType.FundingSourceType;
import emeal.nttdata.yankiservice.model.YankiPaymentResponse;
import reactor.core.publisher.Mono;

public interface PaymentRouteStrategy {

    FundingSourceType getFundingSourceType();

    DestinationType getDestinationType();

    Mono<YankiPaymentResponse> process(PaymentExecutionContext context);

    default boolean supports(FundingSourceType fundingSourceType, DestinationType destinationType) {
        return getFundingSourceType() == fundingSourceType && getDestinationType() == destinationType;
    }
}
