package emeal.nttdata.yankiservice.kafka.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import emeal.nttdata.yankiservice.dto.LinkDebitCardResponseEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
public class YankiLinkDebitCardConsumer {
    private final ObjectMapper objectMapper;

    private final Map<String, CompletableFuture<LinkDebitCardResponseEvent>> pendingResponses =
            new ConcurrentHashMap<>();

    public CompletableFuture<LinkDebitCardResponseEvent> registerPendingResponse(String correlationId) {
        CompletableFuture<LinkDebitCardResponseEvent> future = new CompletableFuture<>();

        pendingResponses.put(correlationId, future);

        future.orTimeout(5, TimeUnit.SECONDS)
                .whenComplete((response, error) -> pendingResponses.remove(correlationId));

        return future;
    }

    @KafkaListener(
            topics = "${kafka.topics.yanki-link-debit-card-response}",
            groupId = "yanki-link-debit-card-group"
    )
    public void listen(String message) {
        try {
            LinkDebitCardResponseEvent response =
                    objectMapper.readValue(message, LinkDebitCardResponseEvent.class);

            CompletableFuture<LinkDebitCardResponseEvent> future =
                    pendingResponses.remove(response.getCorrelationId());

            if (future != null) {
                future.complete(response);
            }
        } catch (Exception e) {
            throw new RuntimeException("Error processing LinkDebitCardResponseEvent", e);
        }
    }
}
