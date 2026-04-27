package emeal.nttdata.yankiservice.service;

import emeal.nttdata.yankiservice.document.YankiDocument;
import emeal.nttdata.yankiservice.dto.LinkDebitCardResponseEvent;
import emeal.nttdata.yankiservice.exception.BusinessRuleException;
import emeal.nttdata.yankiservice.exception.YankiWalletNotFoundException;
import emeal.nttdata.yankiservice.mapper.YankiMapper;
import emeal.nttdata.yankiservice.model.LinkDebitCardRequest;
import emeal.nttdata.yankiservice.model.YankiWalletResponse;
import emeal.nttdata.yankiservice.port.out.DebitCardLinkPort;
import emeal.nttdata.yankiservice.repository.YankiWalletRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.adapter.rxjava.RxJava3Adapter;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DebitCardLinkServiceTest {

    @Mock
    private YankiWalletRepository repository;

    @Mock
    private YankiMapper mapper;

    @Mock
    private DebitCardLinkPort debitCardLinkPort;

    @InjectMocks
    private DebitCardLinkService service;

    @Test
    void linkDebitCard_shouldLinkWalletSuccessfully() {
        YankiDocument wallet = YankiDocument.builder()
                .id("wallet-1")
                .documentNumber("12345678")
                .linkedToDebitCard(Boolean.FALSE)
                .build();
        LinkDebitCardRequest request = new LinkDebitCardRequest("4500123412341234");
        LinkDebitCardResponseEvent responseEvent = LinkDebitCardResponseEvent.builder()
                .success(Boolean.TRUE)
                .debitCardNumber("4500123412341234")
                .linkedAccountId("account-1")
                .build();
        YankiWalletResponse response = new YankiWalletResponse().id("wallet-1");

        when(repository.findById("wallet-1")).thenReturn(Mono.just(wallet));
        when(debitCardLinkPort.requestLink(any())).thenReturn(Mono.just(responseEvent));
        when(repository.save(wallet)).thenReturn(Mono.just(wallet));
        when(mapper.toResponse(wallet)).thenReturn(response);

        StepVerifier.create(RxJava3Adapter.singleToMono(service.linkDebitCard("wallet-1", request)))
                .expectNext(response)
                .verifyComplete();

        verify(repository).findById("wallet-1");
        verify(debitCardLinkPort).requestLink(any());
        verify(mapper).applyLinkDebitCard(wallet, "4500123412341234", "account-1");
        verify(repository).save(wallet);
        verify(mapper).toResponse(wallet);
    }

    @Test
    void linkDebitCard_shouldFailWhenWalletDoesNotExist() {
        when(repository.findById("wallet-404")).thenReturn(Mono.empty());

        StepVerifier.create(RxJava3Adapter.singleToMono(service.linkDebitCard("wallet-404", new LinkDebitCardRequest("4500"))))
                .expectError(YankiWalletNotFoundException.class)
                .verify();

        verify(repository).findById("wallet-404");
    }

    @Test
    void linkDebitCard_shouldFailWhenWalletIsAlreadyLinked() {
        YankiDocument wallet = YankiDocument.builder()
                .id("wallet-1")
                .linkedToDebitCard(Boolean.TRUE)
                .build();

        when(repository.findById("wallet-1")).thenReturn(Mono.just(wallet));

        StepVerifier.create(RxJava3Adapter.singleToMono(service.linkDebitCard("wallet-1", new LinkDebitCardRequest("4500"))))
                .expectError(BusinessRuleException.class)
                .verify();

        verify(repository).findById("wallet-1");
    }
}
