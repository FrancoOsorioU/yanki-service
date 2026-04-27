package emeal.nttdata.yankiservice.kafka.producer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import emeal.nttdata.yankiservice.dto.LinkedDebitCardOperationEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LinkedDebitCardOperationProducer {
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @Value("${kafka.topics.linked-debit-card-operation-request}")
    private String requestTopic;

    public void send(LinkedDebitCardOperationEvent event) {
        try {
            String payload = objectMapper.writeValueAsString(event);
            kafkaTemplate.send(requestTopic, event.getCorrelationId(), payload);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Error serializing LinkedDebitCardOperationEvent", e);
        }
    }
}
