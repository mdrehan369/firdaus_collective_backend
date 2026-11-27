package com.firdauscollective.backend.dtos.category;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

public record SubCategorySummary(
        @Schema(description = "Subcategory identifier", example = "1")
        int id,

        @Schema(description = "Normalized subcategory name", example = "coffee")
        String name,

        @Schema(description = "Creation timestamp", example = "2026-01-15T10:30:00")
        LocalDateTime createdAt
) {
}
