package com.firdauscollective.backend.dtos.product;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.firdauscollective.backend.utils.enums.ProductSizeUnit;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public record CreateProductVariantRequest(
        @Schema(description = "Available stock", example = "25")
        @NotNull
        @PositiveOrZero(message = "Stock must be greater than or equal to 0")
        Integer stock,

        @Schema(description = "Package size", example = "250")
        @NotNull
        @Positive(message = "Size must be greater than 0")
        Float size,

        @Schema(description = "Selling price in paise", example = "45000")
        @NotNull
        @Positive(message = "Price must be greater than 0")
        Integer price,

        @Schema(description = "Compare-at price in paise", example = "50000")
        @NotNull
        @Positive(message = "Compare Price must be greater than 0")
        Integer comparePrice,

        @Schema(description = "Package weight in grams", example = "250")
        @NotNull
        @Positive(message = "Weight must be greater than 0")
        Integer weight,

        @Schema(description = "Unit used for size", example = "CM")
        @NotNull
        ProductSizeUnit unit
) {
    @JsonIgnore
    @AssertTrue(message = "Compare price should be greater than price")
    public boolean isComparePriceValid() {
        return price == null || comparePrice == null || price <= comparePrice;
    }
}
