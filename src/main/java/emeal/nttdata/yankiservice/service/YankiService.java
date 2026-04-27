package emeal.nttdata.yankiservice.service;

import emeal.nttdata.yankiservice.model.LinkDebitCardRequest;
import emeal.nttdata.yankiservice.model.YankiPaymentRequest;
import emeal.nttdata.yankiservice.model.YankiPaymentResponse;
import emeal.nttdata.yankiservice.model.YankiWalletRequest;
import emeal.nttdata.yankiservice.model.YankiWalletResponse;
import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.core.Single;

public interface YankiService {
    Single<YankiWalletResponse> createYankiWallet(YankiWalletRequest request);
    Single<YankiWalletResponse> findYankiWalletById(String id);
    Observable<YankiWalletResponse> findAllYankiWallets();
    Single<YankiWalletResponse> updateYankiWallet(String id, YankiWalletRequest request);
    Completable deleteYankiWallet(String id);
    Single<YankiWalletResponse> findByPhoneNumber(String phoneNumber);
    Single<YankiWalletResponse> linkDebitCard(String id, LinkDebitCardRequest request);
    Single<YankiPaymentResponse> sendPayment(YankiPaymentRequest request);
}
