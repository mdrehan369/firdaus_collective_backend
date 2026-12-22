package com.firdauscollective.backend.dtos.order;

import com.firdauscollective.backend.dtos.auth.ClientAccountResponse;
import com.firdauscollective.backend.utils.enums.Currency;
import com.firdauscollective.backend.utils.enums.OrderStatus;
import com.firdauscollective.backend.utils.enums.PaymentStatus;

import java.time.LocalDateTime;
import java.util.List;

public record OrderResponse(
        Long id,
        String orderNumber,
        ClientAccountResponse account,
        OrderStatus status,
        PaymentStatus paymentStatus,
        Integer items,

        Integer totalAmount,
        Integer shippingCharge,
        Integer subtotal,
        Integer discount,
        Currency currency,

        List<OrderItemResponse> orderItems,
        List<PaymentSummary> payments,

        String shippingPhone,
        String shippingAddress,
        String shippingCity,
        String shippingState,
        String shippingCountry,
        String shippingPostalCode,
        String shippingName,

        LocalDateTime createdAt
) {
}
