package com.firdauscollective.backend.dtos.checkout;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Request to verify a Razorpay payment for the current user's order")
public record VerifyPaymentRequest(
        @Schema(description = "Razorpay order identifier", example = "order_Q1AbCdEfGhIj", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "Order id is required")
        String orderId,

        @Schema(description = "Razorpay payment identifier", example = "pay_Q1AbCdEfGhIj", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "Payment id is required")
        String paymentId,

        @Schema(description = "Razorpay payment signature returned by checkout", example = "9f8d...", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "Signature is required")
        String signature
) {}
