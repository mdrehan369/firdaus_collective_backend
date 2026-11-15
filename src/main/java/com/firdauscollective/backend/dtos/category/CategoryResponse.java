package com.firdauscollective.backend.dtos.category;

import com.firdauscollective.backend.dtos.subcategory.SubCategoryResponse;

import java.time.LocalDateTime;
import java.util.List;

public record CategoryResponse(
        int id,
        String name,
        LocalDateTime createdAt,
        List<SubCategoryResponse> subcategories
) {}