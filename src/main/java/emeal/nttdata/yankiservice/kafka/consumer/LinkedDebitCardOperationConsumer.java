package emeal.nttdata.yankiservice.kafka.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import emeal.nttdata.yankiservice.dto.LinkedDebitCardOperationResponseEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
public class LinkedDebitCardOperationConsumer {

    private final ObjectMapper objectMapper;

    private final Map<String, CompletableFuture<LinkedDebitCardOperationResponseEvent>> pendingResponses =
            new ConcurrentHashMap<>();

    public CompletableFuture<LinkedDebitCardOperationResponseEvent> registerPendingResponse(String correlationId) {
        CompletableFuture<LinkedDebitCardOperationResponseEvent> future = new CompletableFuture<>();

        pendingResponses.put(correlationId, future);

        future.orTimeout(5, TimeUnit.SECONDS)
                .whenComplete((response, error) -> pendingResponses.remove(correlationId));

        return future;
    }

    @KafkaListener(
            topics = "${kafka.topics.linked-debit-card-operation-response}",
            groupId = "yanki-linked-debit-card-operation-group"
    )
    public void listen(String message) {
        try {
            LinkedDebitCardOperationResponseEvent response =
                    objectMapper.readValue(message, LinkedDebitCardOperationResponseEvent.class);

            CompletableFuture<LinkedDebitCardOperationResponseEvent> future =
                    pendingResponses.remove(response.getCorrelationId());

            if (future != null) {
                future.complete(response);
            }
        } catch (Exception e) {
            throw new RuntimeException("Error processing LinkedDebitCardOperationResponseEvent", e);
        }
    }
}
