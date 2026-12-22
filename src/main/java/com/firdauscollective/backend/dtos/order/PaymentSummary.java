package com.firdauscollective.backend.dtos.order;

import com.firdauscollective.backend.utils.enums.PaymentProvider;
import com.firdauscollective.backend.utils.enums.PaymentStatus;

import java.time.LocalDateTime;

public record PaymentSummary(
        PaymentProvider provider,
        String providerOrderId,
        String providerPaymentId,
        PaymentStatus status,
        LocalDateTime createdAt
) {
}
