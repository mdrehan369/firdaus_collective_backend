package com.firdauscollective.backend.dtos.product;

import io.swagger.v3.oas.annotations.media.Schema;

public record ProductListingResponse(
        @Schema(description = "Product identifier", example = "1")
        Long id,

        @Schema(description = "Product title", example = "Arabica Coffee Beans")
        String title,

        @Schema(description = "Unique product slug", example = "a1b2c3d4e5")
        String slug,

        @Schema(description = "Lowest variant price in paise", example = "45000")
        Integer minPrice,

        @Schema(description = "Number of variants", example = "2")
        Long variantCount,

        @Schema(description = "Number of colors", example = "3")
        Long colorCount,

        @Schema(description = "Primary image URL", example = "https://ik.imagekit.io/example/coffee.jpg")
        String imageUrl
) {}
