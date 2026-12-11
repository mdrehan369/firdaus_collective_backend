package com.firdauscollective.backend.controllers.client;

import com.firdauscollective.backend.dtos.category.ClientCategoryResponse;
import com.firdauscollective.backend.dtos.common.PagedResponse;
import com.firdauscollective.backend.dtos.common.PaginationRequest;
import com.firdauscollective.backend.services.CategoryService;
import com.firdauscollective.backend.utils.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/categories")
@Tag(name = "Categories", description = "Category and subcategory endpoints")
public class ClientCategoryController {
    private final CategoryService categoryService;

    public ClientCategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @Operation(
            operationId = "getClientCategories",
            summary = "List categories",
            description = "Returns a paginated, searchable list of categories ordered by the requested sort field."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Categories fetched successfully")
    })
    @Parameter(
            name = "search",
            description = "Case-insensitive category name search",
            example = "bev"
    )
    @Parameter(
            name = "sortBy",
            description = "Allowed sort fields: name, createdAt. Defaults to createdAt.",
            schema = @Schema(allowableValues = {"name", "createdAt"})
    )
    @GetMapping
    public ApiResponse<PagedResponse<ClientCategoryResponse>> getCategories(@ParameterObject @ModelAttribute PaginationRequest paginationRequest) {
        PagedResponse<ClientCategoryResponse> responses = this.categoryService.getClientCategories(paginationRequest);
        return new ApiResponse<>(HttpStatus.OK, "Fetched!", responses);
    }
}
