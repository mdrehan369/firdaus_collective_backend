package com.firdauscollective.backend.dtos.category;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

public record UpdateCategoryRequest (
    @Schema(description = "New category name; a blank value leaves the category unchanged", example = "coffee", maxLength = 100)
    @Size(max = 100, message = "Name must be less than 100 letters")
    String name
) {
    public UpdateCategoryRequest {
        if(name == null) name = "";
    }
}
