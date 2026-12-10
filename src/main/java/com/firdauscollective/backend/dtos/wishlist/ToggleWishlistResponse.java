package com.firdauscollective.backend.dtos.wishlist;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Result of toggling a product in the authenticated user's wishlist")
public record ToggleWishlistResponse(
        @Schema(description = "True when the product was added, false when it was removed", example = "true")
        Boolean toggle
) {
}
