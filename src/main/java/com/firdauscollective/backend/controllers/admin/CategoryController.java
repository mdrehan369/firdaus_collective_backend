package com.firdauscollective.backend.controllers.admin;

import com.firdauscollective.backend.dtos.category.CategoryResponse;
import com.firdauscollective.backend.dtos.category.CreateCategoryRequest;
import com.firdauscollective.backend.dtos.category.UpdateCategoryRequest;
import com.firdauscollective.backend.dtos.common.PagedResponse;
import com.firdauscollective.backend.dtos.common.PaginationRequest;
import com.firdauscollective.backend.dtos.subcategory.CreateSubCategoryRequest;
import com.firdauscollective.backend.dtos.subcategory.SubCategoryResponse;
import com.firdauscollective.backend.dtos.subcategory.UpdateSubCategoryRequest;
import com.firdauscollective.backend.services.CategoryService;
import com.firdauscollective.backend.utils.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/categories")
@Tag(name = "Admin - Categories", description = "Category and subcategory management endpoints")
public class CategoryController {
    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @Operation(
            operationId = "createCategory",
            summary = "Create a category",
            description = "Creates a category after normalizing the name to lowercase. Category names are unique."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Category created"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Invalid request body",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "409",
                    description = "Category name already exists",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class)))
    })
    @PostMapping
    public ApiResponse<CategoryResponse> createCategory(@Valid @RequestBody CreateCategoryRequest request) {
        CategoryResponse created = this.categoryService.createCategory(request);
        return new ApiResponse<>(HttpStatus.CREATED, "Category created successfully!", created);
    }

    @Operation(
            operationId = "getCategories",
            summary = "List categories",
            description = "Returns a paginated, searchable list of categories ordered by the requested sort field."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Categories fetched successfully")
    })
    @GetMapping
    public ApiResponse<PagedResponse<CategoryResponse>> getCategories(@ParameterObject @ModelAttribute PaginationRequest paginationRequest) {
        PagedResponse<CategoryResponse> responses = this.categoryService.getCategories(paginationRequest);
        return new ApiResponse<>(HttpStatus.OK, "Fetched!", responses);
    }

    @Operation(
            operationId = "updateCategory",
            summary = "Update a category",
            description = "Renames a category. A blank name leaves the category unchanged."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Category updated"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Invalid request body",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "Category not found",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "409",
                    description = "Category name already exists",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class)))
    })
    @PatchMapping("/{categoryId}")
    public ApiResponse<CategoryResponse> updateCategory(
            @Parameter(name = "categoryId", description = "Category identifier", example = "1", required = true)
            @PathVariable int categoryId,
            @Valid @RequestBody UpdateCategoryRequest request) {
        CategoryResponse response = this.categoryService.updateCategory(categoryId, request);
        return new ApiResponse<>(HttpStatus.OK, "Updated!", response);
    }

    @Operation(
            operationId = "deleteCategory",
            summary = "Delete a category",
            description = "Deletes a category and its subcategories by ID. Categories with attached products cannot be deleted."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "204",
                    description = "Category deleted",
                    content = @Content),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Products exist with this category",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "Category not found",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class)))
    })
    @DeleteMapping("/{categoryId}")
    public ApiResponse deleteCategory(
            @Parameter(name = "categoryId", description = "Category identifier", example = "1", required = true)
            @PathVariable int categoryId) {
        this.categoryService.deleteCategory(categoryId);
        return new ApiResponse<>(HttpStatus.NO_CONTENT, "Deleted!", null);
    }

    @Operation(
            operationId = "createSubCategory",
            summary = "Create a subcategory",
            description = "Creates a subcategory under an existing category. Names are unique within a category."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Subcategory created"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Invalid request body",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "Category not found",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "409",
                    description = "Subcategory name already exists in this category",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class)))
    })
    @PostMapping("/{categoryId}/subcategories")
    public ApiResponse<SubCategoryResponse> createSubCategory(
            @Parameter(name = "categoryId", description = "Category identifier", example = "1", required = true)
            @PathVariable int categoryId,
            @Valid @RequestBody CreateSubCategoryRequest request) {
        SubCategoryResponse created = this.categoryService.createSubCategory(categoryId, request);
        return new ApiResponse<>(HttpStatus.CREATED, "Created sub category successfully!", created);
    }



    @Operation(
            operationId = "updateSubCategory",
            summary = "Update a subcategory",
            description = "Renames a subcategory. A blank name leaves the subcategory unchanged."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Subcategory updated"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Invalid request body",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "Category or subcategory not found",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "409",
                    description = "Subcategory name already exists in this category",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class)))
    })
    @PatchMapping("/{categoryId}/subcategories/{subCategoryId}")
    public ApiResponse<SubCategoryResponse> updateSubCategory(
            @Parameter(name = "categoryId", description = "Category identifier", example = "1", required = true)
            @PathVariable int categoryId,
            @Parameter(name = "subCategoryId", description = "Subcategory identifier", example = "1", required = true)
            @PathVariable int subCategoryId,
            @Valid @RequestBody UpdateSubCategoryRequest request) {
        SubCategoryResponse response = this.categoryService.updateSubCategory(categoryId, subCategoryId, request);
        return new ApiResponse<>(HttpStatus.OK, "Updated!", response);
    }

    @Operation(
            operationId = "deleteSubCategory",
            summary = "Delete a subcategory",
            description = "Deletes a subcategory. Subcategories with attached products cannot be deleted."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "204",
                    description = "Subcategory deleted",
                    content = @Content),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Products exist with this subcategory",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "Category or subcategory not found",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class)))
    })
    @DeleteMapping("/{categoryId}/subcategories/{subCategoryId}")
    public ApiResponse deleteSubCategory(
            @Parameter(name = "categoryId", description = "Category identifier", example = "1", required = true)
            @PathVariable int categoryId,
            @Parameter(name = "subCategoryId", description = "Subcategory identifier", example = "1", required = true)
            @PathVariable int subCategoryId
    ) {
        this.categoryService.deleteSubCategory(categoryId, subCategoryId);
        return new ApiResponse<>(HttpStatus.NO_CONTENT, "Deleted!", null);
    }
}
