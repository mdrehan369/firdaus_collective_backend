package com.firdauscollective.backend.dtos.product;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record UpdateProductRequest(
        @Schema(description = "Product title", example = "Arabica Coffee Beans")
        @Size(min = 1, max = 255, message = "Title cannot be empty or exceed 255 characters")
        String title,

        @Schema(description = "Whether the product appears in public listings", example = "true")
        Boolean isPublished,

        @Schema(description = "Product description", example = "Freshly roasted arabica beans")
        @Size(max = 2000, message = "Details cannot exceed 2000 characters")
        String details,

        @Schema(description = "Category identifier", example = "1")
        @Positive(message = "Category ID must be positive")
        Integer categoryId,

        @Schema(description = "Subcategory identifier", example = "2")
        @Positive(message = "Sub-category ID must be positive")
        Integer subCategoryId
) {
}
