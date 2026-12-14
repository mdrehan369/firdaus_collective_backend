package com.firdauscollective.backend.dtos.cart;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record UpdateCartItemQuantityRequest(
        @Schema(description = "Quantity change to apply to the cart item", example = "1", minimum = "-100", maximum = "100")
        @NotNull(message = "Quantity change is required")
        @Min(value = -100, message = "Quantity change cannot be less than -100")
        @Max(value = 100, message = "Quantity change cannot be greater than 100")
        Integer updateBy
) {
}
