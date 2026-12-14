package com.firdauscollective.backend.dtos.cart;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record FullCartResponse(
        @Schema(description = "Cart identifier", example = "1")
        Long cartId,

        @Schema(description = "Items currently in the cart")
        List<FullCartItemResponse> items
) {
}
