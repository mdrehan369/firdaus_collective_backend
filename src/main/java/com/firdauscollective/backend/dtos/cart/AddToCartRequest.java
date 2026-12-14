package com.firdauscollective.backend.dtos.cart;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record AddToCartRequest(
        @Schema(description = "Product identifier", example = "1")
        @NotNull(message = "Product id is required")
        @Positive(message = "Product id must be positive")
        Long productId,

        @Schema(description = "Product variant identifier", example = "1")
        @NotNull(message = "Variant id is required")
        @Positive(message = "Variant id must be positive")
        Long variantId,

        @Schema(description = "Product color identifier", example = "1")
        @NotNull(message = "Color id is required")
        @Positive(message = "Color id must be positive")
        Long colorId,

        @Schema(description = "Quantity to add to the cart", example = "2", minimum = "1")
        @NotNull(message = "Quantity is required")
        @Positive(message = "Quantity must be greater than zero")
        Integer quantity
) {
}
