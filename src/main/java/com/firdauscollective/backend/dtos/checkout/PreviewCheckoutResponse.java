package com.firdauscollective.backend.dtos.checkout;

import com.firdauscollective.backend.dtos.cart.FullCartItemResponse;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Checkout preview containing cart items and pricing")
public record PreviewCheckoutResponse(
        @Schema(description = "Cart items included in checkout")
        List<FullCartItemResponse> items,
        @Schema(description = "Pricing summary")
        PricingResponse pricing
) {
}
