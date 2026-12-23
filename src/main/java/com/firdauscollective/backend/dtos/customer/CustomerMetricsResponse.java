package com.firdauscollective.backend.dtos.customer;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Customer and recent order metrics")
public record CustomerMetricsResponse(
        @Schema(description = "Total verified customers plus guest carts", example = "120")
        Long totalCustomers,
        @Schema(description = "Verified customer accounts", example = "100")
        Long verifiedCustomers,
        @Schema(description = "Orders created in the last month excluding pending and cancelled orders", example = "42")
        Long totalOrdersThisMonth,
        @Schema(description = "Revenue in paise from successful payments created in the last month", example = "125000")
        Long totalRevenueThisMonth
) {
}
