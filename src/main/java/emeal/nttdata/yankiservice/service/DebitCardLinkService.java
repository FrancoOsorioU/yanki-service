package emeal.nttdata.yankiservice.service;

import emeal.nttdata.yankiservice.document.YankiDocument;
import emeal.nttdata.yankiservice.dto.LinkDebitCardEvent;
import emeal.nttdata.yankiservice.dto.LinkDebitCardResponseEvent;
import emeal.nttdata.yankiservice.exception.BusinessRuleException;
import emeal.nttdata.yankiservice.exception.YankiWalletNotFoundException;
import emeal.nttdata.yankiservice.mapper.YankiMapper;
import emeal.nttdata.yankiservice.model.LinkDebitCardRequest;
import emeal.nttdata.yankiservice.model.YankiWalletResponse;
import emeal.nttdata.yankiservice.port.out.DebitCardLinkPort;
import emeal.nttdata.yankiservice.repository.YankiWalletRepository;
import io.reactivex.rxjava3.core.Single;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.adapter.rxjava.RxJava3Adapter;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DebitCardLinkService {

    private final YankiWalletRepository repository;
    private final YankiMapper mapper;
    private final DebitCardLinkPort debitCardLinkPort;

    public Single<YankiWalletResponse> linkDebitCard(String id, LinkDebitCardRequest request) {
        return RxJava3Adapter.monoToSingle(
                repository.findById(id)
                        .switchIfEmpty(Mono.error(new YankiWalletNotFoundException(id)))
                        .flatMap(wallet -> {
                            if (Boolean.TRUE.equals(wallet.getLinkedToDebitCard())) {
                                return Mono.error(new BusinessRuleException(
                                        "Yanki wallet already linked to a debit card"
                                ));
                            }

                            String correlationId = UUID.randomUUID().toString();
                            return debitCardLinkPort.requestLink(
                                            LinkDebitCardEvent.builder()
                                                    .correlationId(correlationId)
                                                    .walletId(wallet.getId())
                                                    .debitCardNumber(request.getDebitCardNumber())
                                                    .documentNumber(wallet.getDocumentNumber())
                                                    .flagPay(false)
                                                    .build()
                                    )
                                    .flatMap(response -> handleLinkDebitCardResponse(wallet, response));
                        })
        ).map(mapper::toResponse);
    }

    private Mono<YankiDocument> handleLinkDebitCardResponse(
            YankiDocument wallet,
            LinkDebitCardResponseEvent response) {

        if (Boolean.FALSE.equals(response.getSuccess())) {
            return Mono.error(new BusinessRuleException(response.getMessage()));
        }

        mapper.applyLinkDebitCard(
                wallet,
                response.getDebitCardNumber(),
                response.getLinkedAccountId()
        );

        return repository.save(wallet);
    }
}
