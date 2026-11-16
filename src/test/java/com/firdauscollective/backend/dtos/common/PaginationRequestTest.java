package com.firdauscollective.backend.dtos.common;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class PaginationRequestTest {

    @Test
    void constructor_appliesDefaults() {
        PaginationRequest request = new PaginationRequest(null, null, null, null, null);

        assertThat(request.page()).isEqualTo(1);
        assertThat(request.limit()).isEqualTo(10);
        assertThat(request.search()).isEmpty();
        assertThat(request.sortBy()).isEqualTo("createdAt");
        assertThat(request.sortOrder()).isEqualTo(SortOrder.DESC);
    }

    @Test
    void constructor_normalizesInvalidValues() {
        PaginationRequest request = new PaginationRequest(0, 1000, "  cof  ", "  name  ", SortOrder.ASC);

        assertThat(request.page()).isEqualTo(1);
        assertThat(request.limit()).isEqualTo(100);
        assertThat(request.search()).isEqualTo("cof");
        assertThat(request.sortBy()).isEqualTo("name");
        assertThat(request.sortOrder()).isEqualTo(SortOrder.ASC);
    }

    @Test
    void toPageable_convertsOneIndexedPageToZeroIndexed() {
        PaginationRequest request = new PaginationRequest(2, 20, "cof", "name", SortOrder.ASC);

        Pageable pageable = request.toPageable(Set.of("name", "createdAt"), "createdAt");

        assertThat(pageable.getPageNumber()).isEqualTo(1);
        assertThat(pageable.getPageSize()).isEqualTo(20);
        assertThat(pageable.getSort().getOrderFor("name")).isNotNull();
        assertThat(pageable.getSort().getOrderFor("name").getDirection()).isEqualTo(Sort.Direction.ASC);
    }

    @Test
    void toPageable_usesAllowedSortField() {
        PaginationRequest request = new PaginationRequest(1, 10, "", "name", SortOrder.ASC);

        Pageable pageable = request.toPageable(Set.of("name", "createdAt"), "createdAt");

        assertThat(pageable.getSort().getOrderFor("name")).isNotNull();
        assertThat(pageable.getSort().getOrderFor("createdAt")).isNull();
    }

    @Test
    void toPageable_fallsBackToDefaultForDisallowedSortField() {
        PaginationRequest request = new PaginationRequest(1, 10, "", "unknown", SortOrder.DESC);

        Pageable pageable = request.toPageable(Set.of("name", "createdAt"), "createdAt");

        assertThat(pageable.getSort().getOrderFor("unknown")).isNull();
        assertThat(pageable.getSort().getOrderFor("createdAt")).isNotNull();
        assertThat(pageable.getSort().getOrderFor("createdAt").getDirection()).isEqualTo(Sort.Direction.DESC);
    }
}
