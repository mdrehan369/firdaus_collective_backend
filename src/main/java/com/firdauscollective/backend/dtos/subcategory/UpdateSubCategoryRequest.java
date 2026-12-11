package com.firdauscollective.backend.dtos.subcategory;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

public record UpdateSubCategoryRequest(
        @Schema(description = "New subcategory name; a blank value leaves the subcategory unchanged", example = "coffee", maxLength = 50)
        @Size(max = 50, message = "Name must be less than 50 letters")
                String name
) {
    public UpdateSubCategoryRequest {
        if (name == null) name = "";
    }
}
