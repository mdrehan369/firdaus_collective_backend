package com.firdauscollective.backend.dtos.product;

import com.firdauscollective.backend.dtos.category.CategorySummary;
import com.firdauscollective.backend.dtos.category.SubCategorySummary;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record ProductListingClientResponse(

        @Schema(description = "Product identifier", example = "1")
        Long id,

        @Schema(description = "Product title", example = "Arabica Coffee Beans")
        String title,

        @Schema(description = "Unique product slug", example = "a1b2c3d4e5")
        String slug,

        @Schema(description = "Lowest variant price in paise", example = "45000")
        Integer minPrice,

        @Schema(description = "Category of the product", example = "Oud")
        CategorySummary category,

        @Schema(description = "Sub Category of the product", example = "Light")
        SubCategorySummary subCategory,

        @Schema(description = "Product variants of the product")
        List<ProductVariantResponse> productVariants,

        @Schema(description = "Product colors of the product")
        List<ProductColorResponse> productColors,

        @Schema(description = "Primary image URL", example = "https://ik.imagekit.io/example/coffee.jpg")
        String imageUrl,

        @Schema(description = "Is this product wishlisted by user. Applicable only on login")
        Boolean isWishlisted
) {
}
