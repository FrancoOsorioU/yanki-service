package emeal.nttdata.yankiservice.kafka.adapter;

import emeal.nttdata.yankiservice.dto.YankiPaymentCompletedEvent;
import emeal.nttdata.yankiservice.kafka.producer.YankiPaymentProducer;
import emeal.nttdata.yankiservice.port.out.YankiPaymentEventPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class KafkaYankiPaymentEventAdapter implements YankiPaymentEventPort {

    private final YankiPaymentProducer producer;

    @Override
    public Mono<Void> publish(YankiPaymentCompletedEvent event) {
        return producer.send(event);
    }
}
