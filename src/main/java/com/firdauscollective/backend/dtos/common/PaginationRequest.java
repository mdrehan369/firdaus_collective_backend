package com.firdauscollective.backend.dtos.common;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Set;

@Schema(description = "Sort direction")
enum SortOrder {
    ASC,
    DESC
}

public record PaginationRequest(
        @Schema(description = "Page number (1-based)", example = "1", defaultValue = "1", minimum = "1")
        Integer page,
        @Schema(description = "Page size", example = "10", defaultValue = "10", minimum = "1", maximum = "100")
        Integer limit,
        @Schema(description = "Case-insensitive name search", example = "cof")
        String search,
        @Schema(description = "Sort field", example = "createdAt", allowableValues = {"name", "createdAt"})
        String sortBy,
        @Schema(description = "Sort direction", example = "DESC", defaultValue = "DESC")
        SortOrder sortOrder
) {
    public PaginationRequest {
        if (page == null || page < 1) page = 1;
        if (limit == null || limit < 1) limit = 10;
        if (limit > 100) limit = 100; // Optional cap to protect the DB
        search = (search == null) ? "" : search.trim();
        if(sortBy == null || sortBy.isBlank()) sortBy = "createdAt";
        sortBy = sortBy.trim();
        if(sortOrder == null) sortOrder = SortOrder.DESC;
    }

    public Pageable toPageable(Set<String> allowedSortFields, String defaultSortField) {
        String field = defaultSortField;
        if(allowedSortFields.contains(this.sortBy))
            field = this.sortBy;

        Sort.Direction direction = Sort.Direction.fromString(this.sortOrder.toString());
        return PageRequest.of(this.page-1, this.limit, Sort.by(direction, field));
    }
}