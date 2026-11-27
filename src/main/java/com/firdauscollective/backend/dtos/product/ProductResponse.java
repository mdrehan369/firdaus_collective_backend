package com.firdauscollective.backend.dtos.product;

import com.firdauscollective.backend.dtos.category.CategorySummary;
import com.firdauscollective.backend.dtos.category.SubCategorySummary;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.List;

public record ProductResponse(
        @Schema(description = "Product identifier", example = "1")
        Long id,

        @Schema(description = "Product title", example = "Arabica Coffee Beans")
        String title,

        @Schema(description = "Product description", example = "Freshly roasted arabica beans")
        String details,

        @Schema(description = "Unique product slug", example = "a1b2c3d4e5")
        String slug,

        CategorySummary category,

        SubCategorySummary subCategory,

        @Schema(description = "Product variants")
        List<ProductVariantResponse> productVariants,

        @Schema(description = "Product colors")
        List<ProductColorResponse> productColors,

        @Schema(description = "Assets attached to the product")
        List<ProductAssetResponse> productAssets,

        @Schema(description = "Creation timestamp", example = "2026-01-15T10:30:00")
        LocalDateTime createdAt,

        @Schema(description = "Last update timestamp", example = "2026-01-16T10:30:00")
        LocalDateTime updatedAt
) {
}
