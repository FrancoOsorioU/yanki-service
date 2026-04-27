package emeal.nttdata.yankiservice.service;

import emeal.nttdata.yankiservice.exception.ServiceUnavailableException;
import emeal.nttdata.yankiservice.model.LinkDebitCardRequest;
import emeal.nttdata.yankiservice.model.YankiPaymentRequest;
import emeal.nttdata.yankiservice.model.YankiPaymentResponse;
import emeal.nttdata.yankiservice.model.YankiWalletRequest;
import emeal.nttdata.yankiservice.model.YankiWalletResponse;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.core.Single;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class YankiServiceImpl implements YankiService {

    private final WalletCrudService walletCrudService;
    private final DebitCardLinkService debitCardLinkService;
    private final PaymentOrchestrator paymentOrchestrator;

    @CircuitBreaker(name = "default", fallbackMethod = "fallbackCreate")
    @Override
    public Single<YankiWalletResponse> createYankiWallet(YankiWalletRequest request) {
        return walletCrudService.createYankiWallet(request);
    }

    @CircuitBreaker(name = "default", fallbackMethod = "fallbackFindById")
    @Override
    public Single<YankiWalletResponse> findYankiWalletById(String id) {
        return walletCrudService.findYankiWalletById(id);
    }

    @CircuitBreaker(name = "default", fallbackMethod = "fallbackFindAll")
    @Override
    public Observable<YankiWalletResponse> findAllYankiWallets() {
        return walletCrudService.findAllYankiWallets();
    }

    @CircuitBreaker(name = "default", fallbackMethod = "fallbackUpdate")
    @Override
    public Single<YankiWalletResponse> updateYankiWallet(String id, YankiWalletRequest request) {
        return walletCrudService.updateYankiWallet(id, request);
    }

    @CircuitBreaker(name = "default", fallbackMethod = "fallbackDelete")
    @Override
    public Completable deleteYankiWallet(String id) {
        return walletCrudService.deleteYankiWallet(id);
    }

    @CircuitBreaker(name = "default", fallbackMethod = "fallbackFindByPhone")
    @Override
    public Single<YankiWalletResponse> findByPhoneNumber(String phoneNumber) {
        return walletCrudService.findByPhoneNumber(phoneNumber);
    }

    @CircuitBreaker(name = "default")
    @Override
    public Single<YankiWalletResponse> linkDebitCard(String id, LinkDebitCardRequest request) {
        return debitCardLinkService.linkDebitCard(id, request);
    }

    @Override
    public Single<YankiPaymentResponse> sendPayment(YankiPaymentRequest request) {
        return paymentOrchestrator.sendPayment(request);
    }

    public Single<YankiWalletResponse> fallbackCreate(YankiWalletRequest request, Exception e) {
        return Single.error(new ServiceUnavailableException("yanki-service"));
    }

    public Single<YankiWalletResponse> fallbackFindById(String id, Exception e) {
        return Single.error(new ServiceUnavailableException("yanki-service"));
    }

    public Observable<YankiWalletResponse> fallbackFindAll(Exception e) {
        return Observable.error(new ServiceUnavailableException("yanki-service"));
    }

    public Single<YankiWalletResponse> fallbackUpdate(String id, YankiWalletRequest request, Exception e) {
        return Single.error(new ServiceUnavailableException("yanki-service"));
    }

    public Completable fallbackDelete(String id, Exception e) {
        return Completable.error(new ServiceUnavailableException("yanki-service"));
    }

    public Single<YankiWalletResponse> fallbackFindByPhone(String phoneNumber, Exception e) {
        return Single.error(new ServiceUnavailableException("yanki-service"));
    }
}
