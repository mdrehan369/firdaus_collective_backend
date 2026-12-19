package com.firdauscollective.backend.dtos.checkout;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Checkout pricing summary in paise")
public record PricingResponse(
        @Schema(description = "Subtotal before discount in paise", example = "300000")
        Integer subtotal,
        @Schema(description = "Discount amount in paise", example = "50000")
        Integer discount,
        @Schema(description = "Shipping charges in paise", example = "5000")
        Integer shippingCharges,
        @Schema(description = "Total payable amount in paise", example = "255000")
        Integer totalAmount,
        @Schema(description = "Currency code", example = "INR")
        String currency
) {
}
