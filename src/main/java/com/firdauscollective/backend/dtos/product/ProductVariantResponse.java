package com.firdauscollective.backend.dtos.product;

import com.firdauscollective.backend.utils.enums.ProductSizeUnit;
import io.swagger.v3.oas.annotations.media.Schema;

public record ProductVariantResponse(
        @Schema(description = "Variant identifier", example = "1")
        Long id,

        @Schema(description = "Available stock", example = "25")
        Integer stock,

        @Schema(description = "Selling price in paise", example = "45000")
        Integer price,

        @Schema(description = "Compare-at price in paise", example = "50000")
        Integer comparePrice,

        @Schema(description = "Package weight in grams", example = "250")
        Integer weight,

        @Schema(description = "Package size", example = "250")
        Float size,

        @Schema(description = "Unit used for size", example = "CM")
        ProductSizeUnit unit
) {}
