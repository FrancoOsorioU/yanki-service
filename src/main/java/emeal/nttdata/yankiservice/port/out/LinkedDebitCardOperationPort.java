package emeal.nttdata.yankiservice.port.out;

import emeal.nttdata.yankiservice.dto.LinkedDebitCardOperationEvent;
import emeal.nttdata.yankiservice.dto.LinkedDebitCardOperationResponseEvent;
import reactor.core.publisher.Mono;

public interface LinkedDebitCardOperationPort {

    Mono<LinkedDebitCardOperationResponseEvent> execute(LinkedDebitCardOperationEvent event);
}
