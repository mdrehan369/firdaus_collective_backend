package com.firdauscollective.backend.dtos.common;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record PagedResponse<T>(
        @Schema(description = "Page items")
        List<T> items,
        @Schema(description = "Current page (1-based)", example = "1")
        int page,
        @Schema(description = "Page size", example = "10")
        int limit,
        @Schema(description = "Total number of matching items", example = "42")
        long totalItems,
        @Schema(description = "Total number of pages", example = "5")
        int totalPages,
        @Schema(description = "Whether a next page exists", example = "true")
        boolean hasNext,
        @Schema(description = "Whether a previous page exists", example = "false")
        boolean hasPrevious
) {}
