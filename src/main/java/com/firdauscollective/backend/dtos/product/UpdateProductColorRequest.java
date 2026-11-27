package com.firdauscollective.backend.dtos.product;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

public record UpdateProductColorRequest(
        @Schema(description = "Human-readable color label", example = "Coffee Brown")
        @Size(max = 100)
        String label,

        @Schema(description = "Color code", example = "#6F4E37")
        @Size(max = 16)
        String color
) {
}
