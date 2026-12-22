package com.firdauscollective.backend.dtos.order;

import com.firdauscollective.backend.utils.enums.Currency;
import com.firdauscollective.backend.utils.enums.OrderStatus;
import com.firdauscollective.backend.utils.enums.PaymentStatus;

import java.time.LocalDateTime;

public record OrderSummary(
        Long id,
        String orderNumber,
        String shippingPhone,
        OrderStatus status,
        PaymentStatus paymentStatus,
        Integer items,
        Integer totalAmount,
        Currency currency,
        LocalDateTime createdAt
) {
}
