package com.transactionprocessor.service;

import com.transactionprocessor.model.PaymentRequest;
import com.transactionprocessor.model.PaymentResponse;
import com.transactionprocessor.model.TransactionEntity;
import com.transactionprocessor.repository.TransactionRepository;
import com.transactionprocessor.repository.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;

    @Transactional
    public PaymentResponse processPayment(PaymentRequest request) {

        //validacion de idempotencia
        var existingTx = transactionRepository.findByPaymentId(request.paymentId());
        if (existingTx.isPresent()) {
            return new PaymentResponse(
                    request.paymentId(),
                    existingTx.get().getStatus(),
                    "Transacción procesada previamente (Idempotencia)"
            );
        }

        //validacion de concurrencia
        var user = userRepository.findByIdForUpdate(request.userId())
                .orElseThrow(() -> new RuntimeException("Usuario no existe"));

        if (user.getBalance().compareTo(request.amount()) < 0) {
            saveTransaction(request, "FAILED");
            throw new RuntimeException("Saldo insuficiente");
        }

        user.setBalance(user.getBalance().subtract(request.amount()));
        userRepository.save(user);

        saveTransaction(request, "SUCCESS");

        return new PaymentResponse(request.paymentId(), "SUCCESS", "Pago procesado correctamente");
    }

    private void saveTransaction(PaymentRequest request, String status) {
        var tx = new TransactionEntity();
        tx.setPaymentId(request.paymentId());
        tx.setUserId(request.userId());
        tx.setMerchantId(request.merchantId());
        tx.setAmount(request.amount());
        tx.setCurrency(request.currency());
        tx.setStatus(status);
        transactionRepository.save(tx);
    }
}
