package com.firdauscollective.backend.dtos.product;

import com.firdauscollective.backend.dtos.category.CategorySummary;
import com.firdauscollective.backend.dtos.category.SubCategorySummary;
import io.swagger.v3.oas.annotations.media.Schema;

public record ProductSummary(
        @Schema(description = "Product identifier", example = "1")
        Long id,

        @Schema(description = "Product title", example = "Arabica Coffee Beans")
        String title,

        @Schema(description = "Product description", example = "Freshly roasted arabica beans")
        String details,

        @Schema(description = "Unique product slug", example = "a1b2c3d4e5")
        String slug,

        CategorySummary category,

        SubCategorySummary subCategory
) {}
