package emeal.nttdata.yankiservice.adapterDelegate;

import emeal.nttdata.yankiservice.api.YankiWalletsApiDelegate;
import emeal.nttdata.yankiservice.model.LinkDebitCardRequest;
import emeal.nttdata.yankiservice.model.YankiPaymentRequest;
import emeal.nttdata.yankiservice.model.YankiPaymentResponse;
import emeal.nttdata.yankiservice.model.YankiWalletRequest;
import emeal.nttdata.yankiservice.model.YankiWalletResponse;
import emeal.nttdata.yankiservice.service.ReactiveResilienceExecutor;
import emeal.nttdata.yankiservice.service.YankiService;
import io.reactivex.rxjava3.core.BackpressureStrategy;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.adapter.rxjava.RxJava3Adapter;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class YankiApiDelegateImpl implements YankiWalletsApiDelegate {

    private final YankiService service;
    private final ReactiveResilienceExecutor resilienceExecutor;

    @Override
    public Mono<ResponseEntity<YankiWalletResponse>> createYankiWallet(
            Mono<YankiWalletRequest> yankiWalletRequest,
            ServerWebExchange exchange) {

        return yankiWalletRequest
                .flatMap(request ->
                        RxJava3Adapter.singleToMono(service.createYankiWallet(request))
                )
                .transform(resilienceExecutor::runMono)
                .map(response -> ResponseEntity.status(HttpStatus.CREATED).body(response));
    }

    @Override
    public Mono<ResponseEntity<Void>> deleteYankiWallet(
            String id,
            ServerWebExchange exchange) {

        return RxJava3Adapter.completableToMono(service.deleteYankiWallet(id))
                .transform(resilienceExecutor::runMono)
                .thenReturn(ResponseEntity.<Void>noContent().build());
    }

    @Override
    public Mono<ResponseEntity<Flux<YankiWalletResponse>>> findAllYankiWallets(
            ServerWebExchange exchange) {

        Flux<YankiWalletResponse> flux =
                RxJava3Adapter.observableToFlux(
                                service.findAllYankiWallets(),
                                BackpressureStrategy.BUFFER
                        )
                        .transform(resilienceExecutor::runFlux);

        return Mono.just(ResponseEntity.ok(flux));
    }

    @Override
    public Mono<ResponseEntity<YankiWalletResponse>> findYankiWalletById(
            String id,
            ServerWebExchange exchange) {

        return RxJava3Adapter.singleToMono(service.findYankiWalletById(id))
                .transform(resilienceExecutor::runMono)
                .map(ResponseEntity::ok);
    }

    @Override
    public Mono<ResponseEntity<YankiWalletResponse>> findYankiWalletByPhoneNumber(
            String phoneNumber,
            ServerWebExchange exchange) {

        return RxJava3Adapter.singleToMono(service.findByPhoneNumber(phoneNumber))
                .transform(resilienceExecutor::runMono)
                .map(ResponseEntity::ok);
    }

    @Override
    public Mono<ResponseEntity<YankiWalletResponse>> updateYankiWallet(
            String id,
            Mono<YankiWalletRequest> yankiWalletRequest,
            ServerWebExchange exchange) {

        return yankiWalletRequest
                .flatMap(request ->
                        RxJava3Adapter.singleToMono(service.updateYankiWallet(id, request))
                )
                .transform(resilienceExecutor::runMono)
                .map(ResponseEntity::ok);
    }

    @Override
    public Mono<ResponseEntity<YankiWalletResponse>> linkDebitCard(
            String id,
            Mono<LinkDebitCardRequest> linkDebitCardRequest,
            ServerWebExchange exchange) {

        return linkDebitCardRequest
                .flatMap(request ->
                        RxJava3Adapter.singleToMono(service.linkDebitCard(id, request))
                )
                .transform(resilienceExecutor::runMono)
                .map(ResponseEntity::ok);
    }

    @Override
    public Mono<ResponseEntity<YankiPaymentResponse>> sendPayment(
            Mono<YankiPaymentRequest> yankiPaymentRequest,
            ServerWebExchange exchange) {

        return yankiPaymentRequest
                .flatMap(request ->
                        RxJava3Adapter.singleToMono(service.sendPayment(request))
                )
                .transform(resilienceExecutor::runMono)
                .map(ResponseEntity::ok);
    }

}
