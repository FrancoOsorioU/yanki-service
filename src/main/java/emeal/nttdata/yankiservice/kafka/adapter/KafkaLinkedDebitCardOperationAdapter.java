package emeal.nttdata.yankiservice.kafka.adapter;

import emeal.nttdata.yankiservice.dto.LinkedDebitCardOperationEvent;
import emeal.nttdata.yankiservice.dto.LinkedDebitCardOperationResponseEvent;
import emeal.nttdata.yankiservice.kafka.consumer.LinkedDebitCardOperationConsumer;
import emeal.nttdata.yankiservice.kafka.producer.LinkedDebitCardOperationProducer;
import emeal.nttdata.yankiservice.port.out.LinkedDebitCardOperationPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.concurrent.CompletableFuture;

@Component
@RequiredArgsConstructor
public class KafkaLinkedDebitCardOperationAdapter implements LinkedDebitCardOperationPort {

    private final LinkedDebitCardOperationProducer producer;
    private final LinkedDebitCardOperationConsumer consumer;

    @Override
    public Mono<LinkedDebitCardOperationResponseEvent> execute(LinkedDebitCardOperationEvent event) {
        CompletableFuture<LinkedDebitCardOperationResponseEvent> future =
                consumer.registerPendingResponse(event.getCorrelationId());

        producer.send(event);

        return Mono.fromFuture(future);
    }
}
