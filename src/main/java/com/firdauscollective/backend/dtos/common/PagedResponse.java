package com.firdauscollective.backend.dtos.common;
import java.util.List;

public record PagedResponse<T>(
        List<T> items,
        int page,
        int limit,
        long totalItems,
        int totalPages,
        boolean hasNext,
        boolean hasPrevious
) {}
