package com.firdauscollective.backend.dtos.checkout;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@Schema(description = "Request to create an order from the current user's cart")
public record CreateOrderRequest(
        @Schema(description = "Selected checkout address identifier", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "Address id is required")
        @Positive(message = "Address id must be greater than 0")
        Long addressId
) {
}
