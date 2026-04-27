package emeal.nttdata.yankiservice.port.out;

import emeal.nttdata.yankiservice.dto.LinkDebitCardEvent;
import emeal.nttdata.yankiservice.dto.LinkDebitCardResponseEvent;
import reactor.core.publisher.Mono;

public interface DebitCardLinkPort {

    Mono<LinkDebitCardResponseEvent> requestLink(LinkDebitCardEvent event);
}
