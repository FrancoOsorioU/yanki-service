package emeal.nttdata.yankiservice.kafka.producer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import emeal.nttdata.yankiservice.dto.LinkDebitCardEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class YankiLinkDebitCardProducer {
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @Value("${kafka.topics.yanki-link-debit-card-request}")
    private String requestTopic;

    public void send(LinkDebitCardEvent event) {
        try {
            String payload = objectMapper.writeValueAsString(event);
            kafkaTemplate.send(requestTopic, event.getCorrelationId(), payload);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Error serializing LinkDebitCardEvent", e);
        }
    }
}
