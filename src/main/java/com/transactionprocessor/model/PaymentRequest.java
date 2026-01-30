package com.transactionprocessor.model;

import java.math.BigDecimal;
import java.util.UUID;

public record PaymentRequest(
        Long userId,
        BigDecimal amount,
        String currency,
        Long merchantId,
        UUID paymentId) {
}
