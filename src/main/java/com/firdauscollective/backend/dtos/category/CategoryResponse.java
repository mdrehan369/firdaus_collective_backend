package com.firdauscollective.backend.dtos.category;

import com.firdauscollective.backend.dtos.subcategory.SubCategoryResponse;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.List;

public record CategoryResponse(
        @Schema(description = "Category identifier", example = "1")
        int id,
        @Schema(description = "Normalized category name", example = "beverages")
        String name,
        @Schema(description = "Creation timestamp", example = "2026-01-15T10:30:00")
        LocalDateTime createdAt,
        @Schema(description = "Subcategories belonging to this category")
        List<SubCategoryResponse> subcategories
) {}