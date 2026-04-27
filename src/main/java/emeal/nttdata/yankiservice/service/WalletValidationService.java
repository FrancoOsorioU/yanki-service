package emeal.nttdata.yankiservice.service;

import emeal.nttdata.yankiservice.document.YankiDocument;
import emeal.nttdata.yankiservice.exception.BusinessRuleException;
import emeal.nttdata.yankiservice.model.YankiPaymentRequest;
import emeal.nttdata.yankiservice.model.YankiWalletRequest;
import emeal.nttdata.yankiservice.repository.YankiWalletRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class WalletValidationService {

    private final YankiWalletRepository repository;

    public Mono<Void> validateUniqueFields(YankiWalletRequest request) {
        return repository.existsByPhoneNumber(request.getPhoneNumber())
                .flatMap(exists -> exists
                        ? Mono.error(new BusinessRuleException("Phone number already registered"))
                        : Mono.empty())
                .then(repository.existsByDocumentNumber(request.getDocumentNumber()))
                .flatMap(exists -> exists
                        ? Mono.error(new BusinessRuleException("Document number already registered"))
                        : Mono.empty())
                .then(repository.existsByImei(request.getImei()))
                .flatMap(exists -> exists
                        ? Mono.error(new BusinessRuleException("IMEI already registered"))
                        : Mono.empty())
                .then(repository.existsByEmail(request.getEmail()))
                .flatMap(exists -> exists
                        ? Mono.error(new BusinessRuleException("Email already registered"))
                        : Mono.empty());
    }

    public Mono<Void> validateUpdateUniqueFields(YankiDocument existing, YankiWalletRequest request) {
        Mono<Void> phoneValidation = existing.getPhoneNumber().equals(request.getPhoneNumber())
                ? Mono.empty()
                : repository.existsByPhoneNumber(request.getPhoneNumber())
                .flatMap(exists -> exists
                        ? Mono.error(new BusinessRuleException("Phone number already registered"))
                        : Mono.empty());

        Mono<Void> documentValidation = existing.getDocumentNumber().equals(request.getDocumentNumber())
                ? Mono.empty()
                : repository.existsByDocumentNumber(request.getDocumentNumber())
                .flatMap(exists -> exists
                        ? Mono.error(new BusinessRuleException("Document number already registered"))
                        : Mono.empty());

        Mono<Void> imeiValidation = existing.getImei().equals(request.getImei())
                ? Mono.empty()
                : repository.existsByImei(request.getImei())
                .flatMap(exists -> exists
                        ? Mono.error(new BusinessRuleException("IMEI already registered"))
                        : Mono.empty());

        Mono<Void> emailValidation = existing.getEmail().equals(request.getEmail())
                ? Mono.empty()
                : repository.existsByEmail(request.getEmail())
                .flatMap(exists -> exists
                        ? Mono.error(new BusinessRuleException("Email already registered"))
                        : Mono.empty());

        return phoneValidation
                .then(documentValidation)
                .then(imeiValidation)
                .then(emailValidation);
    }

    public void validatePaymentRequest(YankiDocument source, YankiDocument target, YankiPaymentRequest request) {
        if (!"ACTIVE".equals(source.getStatus())) {
            throw new BusinessRuleException("Source wallet is not active");
        }
        if (!"ACTIVE".equals(target.getStatus())) {
            throw new BusinessRuleException("Target wallet is not active");
        }
        if (source.getPhoneNumber().equals(target.getPhoneNumber())) {
            throw new BusinessRuleException("Source and target cannot be the same");
        }
        if (request.getAmount() == null || request.getAmount() <= 0.1) {
            throw new BusinessRuleException("Amount must be greater than 0.1");
        }
    }
}
