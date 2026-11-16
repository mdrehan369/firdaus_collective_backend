package com.firdauscollective.backend.dtos.subcategory;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateSubCategoryRequest(
        @Schema(description = "Subcategory name", example = "coffee", minLength = 2, maxLength = 50)
        @NotBlank(message = "Category name is required")
        @Size(min = 2, max = 50, message = "Name must be between 2 and 50 characters")
        String name
) {}