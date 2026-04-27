package emeal.nttdata.yankiservice.service;

import emeal.nttdata.yankiservice.document.YankiDocument;
import emeal.nttdata.yankiservice.exception.BusinessRuleException;
import emeal.nttdata.yankiservice.model.YankiPaymentRequest;
import emeal.nttdata.yankiservice.model.YankiWalletRequest;
import emeal.nttdata.yankiservice.repository.YankiWalletRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WalletValidationServiceTest {

    @Mock
    private YankiWalletRepository repository;

    @InjectMocks
    private WalletValidationService service;

    @Test
    void validateUniqueFields_shouldCompleteWhenAllFieldsAreAvailable() {
        YankiWalletRequest request = new YankiWalletRequest()
                .documentType(YankiWalletRequest.DocumentTypeEnum.DNI)
                .documentNumber("12345678")
                .phoneNumber("999111222")
                .imei("123456789012345")
                .email("test@yanki.com");

        when(repository.existsByPhoneNumber("999111222")).thenReturn(Mono.just(false));
        when(repository.existsByDocumentNumber("12345678")).thenReturn(Mono.just(false));
        when(repository.existsByImei("123456789012345")).thenReturn(Mono.just(false));
        when(repository.existsByEmail("test@yanki.com")).thenReturn(Mono.just(false));

        StepVerifier.create(service.validateUniqueFields(request))
                .verifyComplete();

        verify(repository).existsByPhoneNumber("999111222");
        verify(repository).existsByDocumentNumber("12345678");
        verify(repository).existsByImei("123456789012345");
        verify(repository).existsByEmail("test@yanki.com");
    }

    @Test
    void validateUniqueFields_shouldFailWhenPhoneAlreadyExists() {
        YankiWalletRequest request = new YankiWalletRequest()
                .documentType(YankiWalletRequest.DocumentTypeEnum.DNI)
                .documentNumber("12345678")
                .phoneNumber("999111222")
                .imei("123456789012345")
                .email("test@yanki.com");

        when(repository.existsByPhoneNumber("999111222")).thenReturn(Mono.just(true));
        when(repository.existsByDocumentNumber("12345678")).thenReturn(Mono.just(false));
        when(repository.existsByImei("123456789012345")).thenReturn(Mono.just(false));
        when(repository.existsByEmail("test@yanki.com")).thenReturn(Mono.just(false));

        StepVerifier.create(service.validateUniqueFields(request))
                .expectError(BusinessRuleException.class)
                .verify();
    }

    @Test
    void validateUpdateUniqueFields_shouldFailWhenEmailAlreadyExists() {
        YankiDocument existing = YankiDocument.builder()
                .phoneNumber("999111222")
                .documentNumber("12345678")
                .imei("123456789012345")
                .email("old@yanki.com")
                .build();
        YankiWalletRequest request = new YankiWalletRequest()
                .documentType(YankiWalletRequest.DocumentTypeEnum.DNI)
                .documentNumber("12345678")
                .phoneNumber("999111222")
                .imei("123456789012345")
                .email("new@yanki.com");

        when(repository.existsByEmail("new@yanki.com")).thenReturn(Mono.just(true));

        StepVerifier.create(service.validateUpdateUniqueFields(existing, request))
                .expectError(BusinessRuleException.class)
                .verify();

        verify(repository).existsByEmail("new@yanki.com");
    }

    @Test
    void validateUpdateUniqueFields_shouldFailWhenPhoneAlreadyExists() {
        YankiDocument existing = YankiDocument.builder()
                .phoneNumber("999111222")
                .documentNumber("12345678")
                .imei("123456789012345")
                .email("old@yanki.com")
                .build();
        YankiWalletRequest request = new YankiWalletRequest()
                .documentType(YankiWalletRequest.DocumentTypeEnum.DNI)
                .documentNumber("12345678")
                .phoneNumber("999333444")
                .imei("123456789012345")
                .email("old@yanki.com");

        when(repository.existsByPhoneNumber("999333444")).thenReturn(Mono.just(true));

        StepVerifier.create(service.validateUpdateUniqueFields(existing, request))
                .expectError(BusinessRuleException.class)
                .verify();

        verify(repository).existsByPhoneNumber("999333444");
    }

    @Test
    void validatePaymentRequest_shouldFailWhenAmountIsTooLow() {
        YankiDocument source = wallet("999111222", "ACTIVE");
        YankiDocument target = wallet("999333444", "ACTIVE");
        YankiPaymentRequest request = new YankiPaymentRequest("999111222", "999333444", 0.1);

        assertThrows(BusinessRuleException.class, () -> service.validatePaymentRequest(source, target, request));
    }

    private YankiDocument wallet(String phoneNumber, String status) {
        return YankiDocument.builder()
                .phoneNumber(phoneNumber)
                .status(status)
                .build();
    }
}
