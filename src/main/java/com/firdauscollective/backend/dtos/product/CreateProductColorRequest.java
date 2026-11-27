package com.firdauscollective.backend.dtos.product;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateProductColorRequest(
        @Schema(description = "Color code", example = "#6F4E37")
        @NotBlank
        @Size(max = 16)
        String color,

        @Schema(description = "Human-readable color label", example = "Coffee Brown")
        @NotBlank
        @Size(max = 100)
        String label
) {}
