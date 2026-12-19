package com.firdauscollective.backend.dtos.checkout;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Razorpay payment details for client checkout")
public record PaymentResponse(
        @Schema(description = "Payment provider", example = "RAZORPAY")
        String provider,
        @Schema(description = "Razorpay order identifier", example = "order_Q1AbCdEfGhIj")
        String razorpayOrderId,
        @Schema(description = "Amount in paise", example = "249900")
        Integer amount,
        @Schema(description = "Currency code", example = "INR")
        String currency,
        @Schema(description = "Razorpay public key identifier", example = "rzp_test_123")
        String keyId
) {
}
