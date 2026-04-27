package emeal.nttdata.yankiservice.kafka.adapter;

import emeal.nttdata.yankiservice.dto.LinkDebitCardEvent;
import emeal.nttdata.yankiservice.dto.LinkDebitCardResponseEvent;
import emeal.nttdata.yankiservice.kafka.consumer.YankiLinkDebitCardConsumer;
import emeal.nttdata.yankiservice.kafka.producer.YankiLinkDebitCardProducer;
import emeal.nttdata.yankiservice.port.out.DebitCardLinkPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.concurrent.CompletableFuture;

@Component
@RequiredArgsConstructor
public class KafkaDebitCardLinkAdapter implements DebitCardLinkPort {

    private final YankiLinkDebitCardProducer producer;
    private final YankiLinkDebitCardConsumer consumer;

    @Override
    public Mono<LinkDebitCardResponseEvent> requestLink(LinkDebitCardEvent event) {
        CompletableFuture<LinkDebitCardResponseEvent> future =
                consumer.registerPendingResponse(event.getCorrelationId());

        producer.send(event);

        return Mono.fromFuture(future);
    }
}
