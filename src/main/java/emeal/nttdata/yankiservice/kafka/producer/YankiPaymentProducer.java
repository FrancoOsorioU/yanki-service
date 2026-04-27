package emeal.nttdata.yankiservice.kafka.producer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import emeal.nttdata.yankiservice.dto.YankiPaymentCompletedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
@Slf4j
@RequiredArgsConstructor
public class YankiPaymentProducer {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @Value("${kafka.topics.yanki-payment-completed}")
    private String topic;

    public Mono<Void> send(YankiPaymentCompletedEvent event) {
        try {
            String payload = objectMapper.writeValueAsString(event);
            String key = event.getProductId() != null ? event.getProductId() : event.getCustomerId();

            log.info("Sending Yanki payment event to Kafka: topic={}, key={}, payload={}", topic, key, payload);

            return Mono.fromFuture(kafkaTemplate.send(topic, key, payload))
                    .doOnSuccess(result -> log.info(
                            "Yanki payment event sent to Kafka: topic={}, partition={}, offset={}",
                            result.getRecordMetadata().topic(),
                            result.getRecordMetadata().partition(),
                            result.getRecordMetadata().offset()
                    ))
                    .doOnError(error -> log.error(
                            "Error sending Yanki payment event to Kafka: topic={}, key={}",
                            topic,
                            key,
                            error
                    ))
                    .then();
        } catch (JsonProcessingException e) {
            return Mono.error(new RuntimeException("Error serializing YankiPaymentCompletedEvent", e));
        }
    }
}
