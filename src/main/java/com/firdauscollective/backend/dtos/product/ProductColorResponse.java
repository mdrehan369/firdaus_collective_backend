package com.firdauscollective.backend.dtos.product;

import io.swagger.v3.oas.annotations.media.Schema;

public record ProductColorResponse(
        @Schema(description = "Product color identifier", example = "1")
        Long id,

        @Schema(description = "Color code", example = "#6F4E37")
        String color,

        @Schema(description = "Human-readable color label", example = "Coffee Brown")
        String label
) {
}
