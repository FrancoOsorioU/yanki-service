package emeal.nttdata.yankiservice.service;

import emeal.nttdata.yankiservice.exception.ServiceUnavailableException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.circuitbreaker.resilience4j.ReactiveResilience4JCircuitBreakerFactory;
import org.springframework.cloud.client.circuitbreaker.ReactiveCircuitBreaker;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Component
public class ReactiveResilienceExecutor {

    static final String DEFAULT_CIRCUIT_BREAKER = "default";

    private final ReactiveCircuitBreaker circuitBreaker;
    private final String serviceName;

    public ReactiveResilienceExecutor(
            ReactiveResilience4JCircuitBreakerFactory circuitBreakerFactory,
            @Value("${spring.application.name:account-service}") String serviceName) {
        this.circuitBreaker = circuitBreakerFactory.create(DEFAULT_CIRCUIT_BREAKER);
        this.serviceName = serviceName;
    }

    public <T> Mono<T> runMono(Mono<T> publisher) {
        return circuitBreaker.run(
                publisher,
                throwable -> Mono.error(new ServiceUnavailableException(serviceName))
        );
    }

    public <T> Flux<T> runFlux(Flux<T> publisher) {
        return circuitBreaker.run(
                publisher,
                throwable -> Flux.error(new ServiceUnavailableException(serviceName))
        );
    }
}
