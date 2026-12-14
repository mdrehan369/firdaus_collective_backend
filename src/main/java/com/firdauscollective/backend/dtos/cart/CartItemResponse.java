package com.firdauscollective.backend.dtos.cart;

import io.swagger.v3.oas.annotations.media.Schema;

public record CartItemResponse(
        @Schema(description = "Cart item identifier", example = "1")
        Long id,

        @Schema(description = "Product identifier", example = "1")
        Long productId,

        @Schema(description = "Product variant identifier", example = "1")
        Long variantId,

        @Schema(description = "Product color identifier", example = "1")
        Long colorId,

        @Schema(description = "Quantity in the cart", example = "2")
        Integer quantity
) {
}
