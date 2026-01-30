package com.transactionprocessor.model;

import java.util.UUID;

public record PaymentResponse(
        UUID paymentId,
        String status,
        String message) {
}
