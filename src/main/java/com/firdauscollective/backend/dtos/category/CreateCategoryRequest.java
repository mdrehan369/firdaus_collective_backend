package com.firdauscollective.backend.dtos.category;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateCategoryRequest(
        @Schema(description = "Category name", example = "beverages", minLength = 1, maxLength = 100)
        @NotBlank(message = "Category name is required")
        @Size(min = 1, max = 100, message = "Name must be between 2 and 100 characters")
        String name
) {}