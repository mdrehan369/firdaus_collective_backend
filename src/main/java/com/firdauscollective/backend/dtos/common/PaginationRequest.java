package com.firdauscollective.backend.dtos.common;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Set;

enum SortOrder {
    ASC,
    DESC
}

public record PaginationRequest(
        Integer page,
        Integer limit,
        String search,
        String sortBy,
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
        String field = this.sortBy;
        if(allowedSortFields.contains(this.sortBy))
            field = defaultSortField;

        Sort.Direction direction = Sort.Direction.fromString(this.sortOrder.toString());
        return PageRequest.of(this.page-1, this.limit, Sort.by(direction, field));
    }
}