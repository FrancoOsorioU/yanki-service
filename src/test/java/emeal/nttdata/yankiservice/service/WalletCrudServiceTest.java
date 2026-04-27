package emeal.nttdata.yankiservice.service;

import emeal.nttdata.yankiservice.document.YankiDocument;
import emeal.nttdata.yankiservice.exception.BusinessRuleException;
import emeal.nttdata.yankiservice.exception.YankiWalletNotFoundException;
import emeal.nttdata.yankiservice.mapper.YankiMapper;
import emeal.nttdata.yankiservice.model.YankiWalletRequest;
import emeal.nttdata.yankiservice.model.YankiWalletResponse;
import emeal.nttdata.yankiservice.repository.YankiWalletRepository;
import io.reactivex.rxjava3.core.BackpressureStrategy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.adapter.rxjava.RxJava3Adapter;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WalletCrudServiceTest {

    @Mock
    private YankiWalletRepository repository;

    @Mock
    private YankiMapper mapper;

    @Mock
    private WalletValidationService walletValidationService;

    @InjectMocks
    private WalletCrudService service;

    @Test
    void createYankiWallet_shouldCreateWalletSuccessfully() {
        YankiWalletRequest request = walletRequest();
        YankiDocument document = walletDocument("wallet-1", 0.0);
        YankiWalletResponse response = walletResponse("wallet-1", "999111222");

        when(walletValidationService.validateUniqueFields(request)).thenReturn(Mono.empty());
        when(mapper.toDocumentForCreate(request)).thenReturn(document);
        when(repository.save(document)).thenReturn(Mono.just(document));
        when(mapper.toResponse(document)).thenReturn(response);

        StepVerifier.create(RxJava3Adapter.singleToMono(service.createYankiWallet(request)))
                .expectNext(response)
                .verifyComplete();

        verify(walletValidationService).validateUniqueFields(request);
        verify(mapper).toDocumentForCreate(request);
        verify(repository).save(document);
        verify(mapper).toResponse(document);
    }

    @Test
    void findYankiWalletById_shouldFailWhenWalletDoesNotExist() {
        when(repository.findById("wallet-404")).thenReturn(Mono.empty());

        StepVerifier.create(RxJava3Adapter.singleToMono(service.findYankiWalletById("wallet-404")))
                .expectError(YankiWalletNotFoundException.class)
                .verify();

        verify(repository).findById("wallet-404");
    }

    @Test
    void findAllYankiWallets_shouldReturnMappedWallets() {
        YankiDocument first = walletDocument("wallet-1", 10.0);
        YankiDocument second = walletDocument("wallet-2", 20.0);
        YankiWalletResponse firstResponse = walletResponse("wallet-1", "999111222");
        YankiWalletResponse secondResponse = walletResponse("wallet-2", "999333444");

        when(repository.findAll()).thenReturn(Flux.just(first, second));
        when(mapper.toResponse(first)).thenReturn(firstResponse);
        when(mapper.toResponse(second)).thenReturn(secondResponse);

        StepVerifier.create(RxJava3Adapter.observableToFlux(service.findAllYankiWallets(), BackpressureStrategy.BUFFER))
                .expectNext(firstResponse, secondResponse)
                .verifyComplete();

        verify(repository).findAll();
        verify(mapper).toResponse(first);
        verify(mapper).toResponse(second);
    }

    @Test
    void updateYankiWallet_shouldUpdateWalletSuccessfully() {
        YankiWalletRequest request = walletRequest();
        YankiDocument existing = walletDocument("wallet-1", 45.0);
        YankiWalletResponse response = walletResponse("wallet-1", "999111222");

        when(repository.findById("wallet-1")).thenReturn(Mono.just(existing));
        when(walletValidationService.validateUpdateUniqueFields(existing, request)).thenReturn(Mono.empty());
        when(repository.save(existing)).thenReturn(Mono.just(existing));
        when(mapper.toResponse(existing)).thenReturn(response);

        StepVerifier.create(RxJava3Adapter.singleToMono(service.updateYankiWallet("wallet-1", request)))
                .expectNext(response)
                .verifyComplete();

        verify(repository).findById("wallet-1");
        verify(walletValidationService).validateUpdateUniqueFields(existing, request);
        verify(mapper).updateDocument(existing, request);
        verify(repository).save(existing);
        verify(mapper).toResponse(existing);
    }

    @Test
    void deleteYankiWallet_shouldDeleteExistingWallet() {
        YankiDocument document = walletDocument("wallet-1", 0.0);

        when(repository.findById("wallet-1")).thenReturn(Mono.just(document));
        when(repository.deleteById("wallet-1")).thenReturn(Mono.empty());

        StepVerifier.create(RxJava3Adapter.completableToMono(service.deleteYankiWallet("wallet-1")))
                .verifyComplete();

        verify(repository).findById("wallet-1");
        verify(repository).deleteById("wallet-1");
    }

    @Test
    void findByPhoneNumber_shouldFailWhenWalletDoesNotExist() {
        when(repository.findByPhoneNumber("999111222")).thenReturn(Mono.empty());

        StepVerifier.create(RxJava3Adapter.singleToMono(service.findByPhoneNumber("999111222")))
                .expectError(BusinessRuleException.class)
                .verify();

        verify(repository).findByPhoneNumber("999111222");
    }

    private YankiWalletRequest walletRequest() {
        return new YankiWalletRequest()
                .documentType(YankiWalletRequest.DocumentTypeEnum.DNI)
                .documentNumber("12345678")
                .phoneNumber("999111222")
                .imei("123456789012345")
                .email("test@yanki.com");
    }

    private YankiDocument walletDocument(String id, Double balance) {
        return YankiDocument.builder()
                .id(id)
                .documentNumber("12345678")
                .documentType("DNI")
                .phoneNumber("999111222")
                .imei("123456789012345")
                .email("test@yanki.com")
                .balance(balance)
                .status("ACTIVE")
                .linkedToDebitCard(Boolean.FALSE)
                .build();
    }

    private YankiWalletResponse walletResponse(String id, String phoneNumber) {
        YankiWalletResponse response = new YankiWalletResponse();
        response.setId(id);
        response.setPhoneNumber(phoneNumber);
        response.setStatus("ACTIVE");
        return response;
    }
}
