package emeal.nttdata.yankiservice.service;

import emeal.nttdata.yankiservice.exception.BusinessRuleException;
import emeal.nttdata.yankiservice.exception.YankiWalletNotFoundException;
import emeal.nttdata.yankiservice.mapper.YankiMapper;
import emeal.nttdata.yankiservice.model.YankiWalletRequest;
import emeal.nttdata.yankiservice.model.YankiWalletResponse;
import emeal.nttdata.yankiservice.repository.YankiWalletRepository;
import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.core.Single;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.adapter.rxjava.RxJava3Adapter;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class WalletCrudService {

    private final YankiWalletRepository repository;
    private final YankiMapper mapper;
    private final WalletValidationService walletValidationService;

    public Single<YankiWalletResponse> createYankiWallet(YankiWalletRequest request) {
        return RxJava3Adapter.monoToSingle(
                walletValidationService.validateUniqueFields(request)
                        .then(Mono.fromCallable(() -> mapper.toDocumentForCreate(request)))
                        .flatMap(repository::save)
        ).map(mapper::toResponse);
    }

    public Single<YankiWalletResponse> findYankiWalletById(String id) {
        return RxJava3Adapter.monoToSingle(
                repository.findById(id)
                        .switchIfEmpty(Mono.error(new YankiWalletNotFoundException(id)))
        ).map(mapper::toResponse);
    }

    public Observable<YankiWalletResponse> findAllYankiWallets() {
        return RxJava3Adapter.fluxToObservable(
                repository.findAll()
        ).map(mapper::toResponse);
    }

    public Single<YankiWalletResponse> updateYankiWallet(String id, YankiWalletRequest request) {
        return RxJava3Adapter.monoToSingle(
                repository.findById(id)
                        .switchIfEmpty(Mono.error(new YankiWalletNotFoundException(id)))
                        .flatMap(existing ->
                                walletValidationService.validateUpdateUniqueFields(existing, request)
                                        .then(Mono.fromCallable(() -> {
                                            mapper.updateDocument(existing, request);
                                            return existing;
                                        }))
                        )
                        .flatMap(repository::save)
        ).map(mapper::toResponse);
    }

    public Completable deleteYankiWallet(String id) {
        return RxJava3Adapter.monoToCompletable(
                repository.findById(id)
                        .switchIfEmpty(Mono.error(new YankiWalletNotFoundException(id)))
                        .flatMap(doc -> repository.deleteById(doc.getId()))
        );
    }

    public Single<YankiWalletResponse> findByPhoneNumber(String phoneNumber) {
        return RxJava3Adapter.monoToSingle(
                repository.findByPhoneNumber(phoneNumber)
                        .switchIfEmpty(Mono.error(new BusinessRuleException(
                                "Yanki wallet not found with phone number: " + phoneNumber)))
        ).map(mapper::toResponse);
    }
}
