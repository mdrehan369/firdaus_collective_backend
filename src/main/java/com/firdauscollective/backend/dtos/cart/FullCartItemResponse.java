package com.firdauscollective.backend.dtos.cart;

import com.firdauscollective.backend.dtos.product.ProductColorResponse;
import com.firdauscollective.backend.dtos.product.ProductSummary;
import com.firdauscollective.backend.dtos.product.ProductVariantResponse;
import io.swagger.v3.oas.annotations.media.Schema;

public record FullCartItemResponse(
        @Schema(description = "Cart item identifier", example = "1")
        Long id,

        @Schema(description = "Product summary")
        ProductSummary product,

        @Schema(description = "Selected product variant")
        ProductVariantResponse variant,

        @Schema(description = "Selected product color")
        ProductColorResponse color,

        @Schema(description = "Quantity in the cart", example = "2")
        Integer quantity
) {
}