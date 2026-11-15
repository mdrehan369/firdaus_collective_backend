package com.firdauscollective.backend.dtos.category;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateCategoryRequest(
        @NotBlank(message = "Category name is required")
        @Size(min = 1, max = 100, message = "Name must be between 2 and 100 characters")
        String name
) {}