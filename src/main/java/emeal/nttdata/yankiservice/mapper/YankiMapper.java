package emeal.nttdata.yankiservice.mapper;

import emeal.nttdata.yankiservice.document.YankiDocument;
import emeal.nttdata.yankiservice.dto.YankiPaymentCompletedEvent;
import emeal.nttdata.yankiservice.model.YankiPaymentRequest;
import emeal.nttdata.yankiservice.model.YankiPaymentResponse;
import emeal.nttdata.yankiservice.utils.GlobalConstants;
import emeal.nttdata.yankiservice.model.YankiWalletRequest;
import emeal.nttdata.yankiservice.model.YankiWalletResponse;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.OffsetDateTime;

@Component
public class YankiMapper {

    public YankiPaymentResponse toPaymentResponse(
            String transactionId,
            YankiDocument sourceWallet,
            YankiDocument targetWallet,
            Double amount,
            String status,
            OffsetDateTime timestamp
    ) {
        return new YankiPaymentResponse()
                .transactionId(transactionId)
                .sourcePhoneNumber(sourceWallet.getPhoneNumber())
                .targetPhoneNumber(targetWallet.getPhoneNumber())
                .amount(amount)
                .status(status)
                .timestamp(timestamp);
    }

    public YankiPaymentCompletedEvent toPaymentCompletedEvent(
            YankiDocument sourceWallet,
            YankiDocument targetWallet,
            YankiPaymentRequest request,
            OffsetDateTime timestamp
    ) {
        return YankiPaymentCompletedEvent.builder()
                .customerId(null)
                .productId(sourceWallet.getId())
                .productType("YANKI_WALLET")
                .transactionType("YANKI_PAYMENT")
                .amount(request.getAmount())
                .commission(0.0)
                .description("Payment from " + sourceWallet.getPhoneNumber()
                        + " to " + targetWallet.getPhoneNumber())
                .targetProductId(targetWallet.getId())
                .accountNumber(sourceWallet.getPhoneNumber())
                .targetAccountNumber(targetWallet.getPhoneNumber())
                .createdAt(timestamp)
                .build();
    }

    public void applyLinkDebitCard(YankiDocument wallet, String debitCardNumber, String linkedAccountId){
        wallet.setLinkedToDebitCard(Boolean.TRUE);
        wallet.setLinkedDebitCardNumber(debitCardNumber);
        wallet.setLinkedAccountId(linkedAccountId);
    }

    public YankiDocument toDocumentForCreate(YankiWalletRequest request) {
        if (request == null) {
            return null;
        }

        return YankiDocument.builder()
                .documentType(request.getDocumentType() != null ? request.getDocumentType().getValue() : null)
                .documentNumber(request.getDocumentNumber())
                .phoneNumber(request.getPhoneNumber())
                .imei(request.getImei())
                .email(request.getEmail())
                .balance(0.0)
                .status(GlobalConstants.STT_ACTIV)
                .linkedToDebitCard(Boolean.FALSE)
                .linkedDebitCardNumber(null)
                .linkedAccountId(null)
                .createdAt(Instant.now())
                .build();
    }

    public YankiWalletResponse toResponse(YankiDocument document) {
        if (document == null) {
            return null;
        }

        YankiWalletResponse response = new YankiWalletResponse();
        response.setId(document.getId());
        response.setDocumentType(document.getDocumentType());
        response.setDocumentNumber(document.getDocumentNumber());
        response.setPhoneNumber(document.getPhoneNumber());
        response.setImei(document.getImei());
        response.setEmail(document.getEmail());
        response.setBalance(document.getBalance());
        response.setStatus(document.getStatus());
        response.setLinkedToDebitCard(document.getLinkedToDebitCard());
        response.setLinkedDebitCardNumber(document.getLinkedDebitCardNumber());
        response.setLinkedAccountId(document.getLinkedAccountId());
        response.setCreatedAt(document.getCreatedAt() != null ? OffsetDateTime.ofInstant(document.getCreatedAt(), java.time.ZoneOffset.UTC) : null);
        return response;
    }

    public void updateDocument(YankiDocument existing, YankiWalletRequest request) {
        if (existing == null || request == null) {
            return;
        }

        existing.setDocumentType(request.getDocumentType() != null ? request.getDocumentType().getValue() : null);
        existing.setDocumentNumber(request.getDocumentNumber());
        existing.setPhoneNumber(request.getPhoneNumber());
        existing.setImei(request.getImei());
        existing.setEmail(request.getEmail());
    }

    public YankiPaymentCompletedEvent toPaymentCompletedEvent(
            YankiDocument source,
            YankiDocument target,
            YankiPaymentRequest request,
            OffsetDateTime timestamp,
            String fundingSource,
            String destinationType
    ) {
        boolean sourceFromLinkedDebitCard = "LINKED_DEBIT_CARD".equals(fundingSource);
        boolean targetToLinkedDebitCard = "LINKED_DEBIT_CARD".equals(destinationType);

        String sourceProductId = sourceFromLinkedDebitCard
                ? source.getLinkedAccountId()
                : source.getId();

        String sourceProductType = sourceFromLinkedDebitCard
                ? "ACCOUNT"
                : "YANKI";

        String sourceAccountNumber = sourceFromLinkedDebitCard
                ? source.getLinkedDebitCardNumber()
                : source.getPhoneNumber();

        String targetProductId = targetToLinkedDebitCard
                ? target.getLinkedAccountId()
                : target.getId();

        String targetProductType = targetToLinkedDebitCard
                ? "ACCOUNT"
                : "YANKI";

        String targetAccountNumber = targetToLinkedDebitCard
                ? target.getLinkedDebitCardNumber()
                : target.getPhoneNumber();

        String description = buildPaymentDescription(
                source.getPhoneNumber(),
                target.getPhoneNumber(),
                fundingSource,
                destinationType
        );
        return YankiPaymentCompletedEvent.builder()
                .customerId(source.getDocumentNumber())
                .productId(sourceProductId)
                .productType(sourceProductType)
                .transactionType("PAYMENT_YANKI")
                .amount(request.getAmount())
                .commission(0.0)
                .description(description)
                .targetProductId(targetProductId)
                .targetProductType(targetProductType)
                .accountNumber(sourceAccountNumber)
                .targetAccountNumber(targetAccountNumber)
                .fundingSource(fundingSource)
                .destinationType(destinationType)
                .createdAt(timestamp)
                .build();
    }

    private String buildPaymentDescription(
            String sourcePhoneNumber,
            String targetPhoneNumber,
            String fundingSource,
            String destinationType
    ) {
        return "Yanki payment from " + sourcePhoneNumber
                + " to " + targetPhoneNumber
                + " | fundingSource=" + fundingSource
                + " | destinationType=" + destinationType;
    }
}
