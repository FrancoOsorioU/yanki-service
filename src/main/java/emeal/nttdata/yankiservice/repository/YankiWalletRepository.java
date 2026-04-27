package emeal.nttdata.yankiservice.repository;

import emeal.nttdata.yankiservice.document.YankiDocument;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

@Repository
public interface YankiWalletRepository extends ReactiveMongoRepository<YankiDocument, String> {

    Mono<YankiDocument> findByPhoneNumber(String phoneNumber);

    Mono<Boolean> existsByPhoneNumber(String phoneNumber);
    Mono<Boolean> existsByDocumentNumber(String documentNumber);
    Mono<Boolean> existsByImei(String imei);
    Mono<Boolean> existsByEmail(String email);
}
