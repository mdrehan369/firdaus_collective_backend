package com.firdauscollective.backend.dtos.checkout;

import com.firdauscollective.backend.utils.enums.OrderStatus;
import com.firdauscollective.backend.utils.enums.PaymentStatus;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Payment verification response")
public record VerifyPaymentResponse(
        @Schema(description = "Internal order identifier", example = "1")
        Long orderId,
        @Schema(description = "Internal order number", example = "A1B2C3D4E5")
        String orderNumber,
        @Schema(description = "Order status after verification", example = "CONFIRMED")
        OrderStatus orderStatus,
        @Schema(description = "Payment status after verification", example = "SUCCESS")
        PaymentStatus paymentStatus,
        @Schema(description = "Razorpay payment identifier", example = "pay_Q1AbCdEfGhIj")
        String paymentId
) {
}
