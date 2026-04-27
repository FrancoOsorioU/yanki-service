package emeal.nttdata.yankiservice.port.out;

import emeal.nttdata.yankiservice.dto.YankiPaymentCompletedEvent;
import reactor.core.publisher.Mono;

public interface YankiPaymentEventPort {

    Mono<Void> publish(YankiPaymentCompletedEvent event);
}
