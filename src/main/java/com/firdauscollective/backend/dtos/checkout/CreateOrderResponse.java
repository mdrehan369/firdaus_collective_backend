package com.firdauscollective.backend.dtos.checkout;

import com.firdauscollective.backend.utils.enums.OrderStatus;
import com.firdauscollective.backend.utils.enums.PaymentStatus;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Order creation response containing order and Razorpay payment details")
public record CreateOrderResponse(
        @Schema(description = "Internal order identifier", example = "1")
        Long orderId,
        @Schema(description = "Order status", example = "PENDING")
        OrderStatus orderStatus,
        @Schema(description = "Payment status", example = "PENDING")
        PaymentStatus paymentStatus,
        @Schema(description = "Total amount in paise", example = "249900")
        Integer amount,
        @Schema(description = "Currency code", example = "INR")
        String currency,
        @Schema(description = "Razorpay payment details used by the client checkout")
        PaymentResponse payment
) {
}
