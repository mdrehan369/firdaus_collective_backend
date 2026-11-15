package com.firdauscollective.backend.dtos.category;

import jakarta.validation.constraints.Size;

public record UpdateCategoryRequest (
    @Size(max = 100, message = "Name must be less than 100 letters")
    String name
) {
    public UpdateCategoryRequest {
        if(name == null) name = "";
    }
}
