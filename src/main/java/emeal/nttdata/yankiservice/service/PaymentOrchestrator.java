package emeal.nttdata.yankiservice.service;

import emeal.nttdata.yankiservice.document.YankiDocument;
import emeal.nttdata.yankiservice.dto.enumType.DestinationType;
import emeal.nttdata.yankiservice.dto.enumType.FundingSourceType;
import emeal.nttdata.yankiservice.exception.BusinessRuleException;
import emeal.nttdata.yankiservice.model.YankiPaymentRequest;
import emeal.nttdata.yankiservice.model.YankiPaymentResponse;
import emeal.nttdata.yankiservice.repository.YankiWalletRepository;
import io.reactivex.rxjava3.core.Single;
import org.springframework.stereotype.Service;
import reactor.adapter.rxjava.RxJava3Adapter;
import reactor.core.publisher.Mono;

import java.time.OffsetDateTime;
import java.util.List;

@Service
public class PaymentOrchestrator {

    private final YankiWalletRepository repository;
    private final WalletValidationService walletValidationService;
    private final List<PaymentRouteStrategy> paymentRouteStrategies;

    public PaymentOrchestrator(
            YankiWalletRepository repository,
            WalletValidationService walletValidationService,
            List<PaymentRouteStrategy> paymentRouteStrategies) {
        this.repository = repository;
        this.walletValidationService = walletValidationService;
        this.paymentRouteStrategies = paymentRouteStrategies;
    }

    public Single<YankiPaymentResponse> sendPayment(YankiPaymentRequest request) {
        Mono<YankiDocument> sourceMono = repository
                .findByPhoneNumber(request.getSourcePhoneNumber())
                .switchIfEmpty(Mono.error(new BusinessRuleException("Source wallet not found")));

        Mono<YankiDocument> targetMono = repository
                .findByPhoneNumber(request.getTargetPhoneNumber())
                .switchIfEmpty(Mono.error(new BusinessRuleException("Target wallet not found")));

        return RxJava3Adapter.monoToSingle(
                Mono.zip(sourceMono, targetMono)
                        .flatMap(tuple -> {
                            YankiDocument source = tuple.getT1();
                            YankiDocument target = tuple.getT2();

                            walletValidationService.validatePaymentRequest(source, target, request);

                            OffsetDateTime timestamp = OffsetDateTime.now();

                            FundingSourceType fundingSource = resolveFundingSource(source, request);
                            DestinationType destinationType = resolveDestinationType(target);

                            return routePayment(source, target, request, timestamp, fundingSource, destinationType);
                        })
        );
    }

    private FundingSourceType resolveFundingSource(YankiDocument source, YankiPaymentRequest request) {
        if (source.getBalance() >= request.getAmount()) {
            return FundingSourceType.YANKI_BALANCE;
        }

        if (Boolean.TRUE.equals(source.getLinkedToDebitCard())) {
            return FundingSourceType.LINKED_DEBIT_CARD;
        }

        throw new BusinessRuleException("Insufficient balance and no linked debit card");
    }

    private DestinationType resolveDestinationType(YankiDocument target) {
        if (Boolean.TRUE.equals(target.getLinkedToDebitCard())) {
            return DestinationType.LINKED_DEBIT_CARD;
        }
        return DestinationType.YANKI_BALANCE;
    }

    private Mono<YankiPaymentResponse> routePayment(
            YankiDocument source,
            YankiDocument target,
            YankiPaymentRequest request,
            OffsetDateTime timestamp,
            FundingSourceType fundingSource,
            DestinationType destinationType) {

        PaymentExecutionContext context = new PaymentExecutionContext(source, target, request, timestamp);

        return paymentRouteStrategies.stream()
                .filter(strategy -> strategy.supports(fundingSource, destinationType))
                .findFirst()
                .map(strategy -> strategy.process(context))
                .orElseGet(() -> Mono.error(new BusinessRuleException(
                        "Unsupported payment route: " + fundingSource + " -> " + destinationType
                )));
    }
}
