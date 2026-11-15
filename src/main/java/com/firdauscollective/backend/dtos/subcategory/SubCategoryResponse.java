package com.firdauscollective.backend.dtos.subcategory;

import java.time.LocalDateTime;

public record SubCategoryResponse(
        int id,
        String name,
        LocalDateTime createdAt
) {}