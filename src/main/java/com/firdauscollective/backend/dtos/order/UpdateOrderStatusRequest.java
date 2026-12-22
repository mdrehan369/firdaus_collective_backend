package com.firdauscollective.backend.dtos.order;

import com.firdauscollective.backend.utils.enums.OrderStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record UpdateOrderStatusRequest(
        @NotNull(message = "Order status is required")
        @Schema(
                description = "Next status in the order lifecycle",
                example = "PROCESSING",
                allowableValues = {"PENDING", "CONFIRMED", "PROCESSING", "SHIPPED", "DELIVERED", "CANCELLED"}
        )
        OrderStatus status
) {
}
