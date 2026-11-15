package com.firdauscollective.backend.controllers.admin;

import com.firdauscollective.backend.dtos.category.CategoryResponse;
import com.firdauscollective.backend.dtos.category.CreateCategoryRequest;
import com.firdauscollective.backend.dtos.category.UpdateCategoryRequest;
import com.firdauscollective.backend.dtos.common.PagedResponse;
import com.firdauscollective.backend.dtos.common.PaginationRequest;
import com.firdauscollective.backend.dtos.subcategory.CreateSubCategoryRequest;
import com.firdauscollective.backend.dtos.subcategory.SubCategoryResponse;
import com.firdauscollective.backend.services.CategoryService;
import com.firdauscollective.backend.utils.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/categories")
public class CategoryController {
    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @PostMapping
    public ApiResponse<CategoryResponse> createCategory(@Valid @RequestBody CreateCategoryRequest request) {
        CategoryResponse created = this.categoryService.createCategory(request);
        return new ApiResponse<>(HttpStatus.CREATED, "Category created successfully!", created);
    }

    @GetMapping
    public ApiResponse<PagedResponse<CategoryResponse>> getCategories(@ModelAttribute PaginationRequest paginationRequest) {
        PagedResponse<CategoryResponse> responses = this.categoryService.getCategories(paginationRequest);
        return new ApiResponse<>(HttpStatus.OK, "Fetched!", responses);
    }

    @PatchMapping("/{categoryId}")
    public ApiResponse<CategoryResponse> updateCategory(@PathVariable int categoryId, @Valid @RequestBody UpdateCategoryRequest request) {
        CategoryResponse response = this.categoryService.updateCategory(categoryId, request);
        return new ApiResponse<>(HttpStatus.OK, "Updated!", response);
    }

    @DeleteMapping("/{categoryId}")
    public ApiResponse deleteCategory(@PathVariable int categoryId) {
        this.categoryService.deleteCategory(categoryId);
        return new ApiResponse<>(HttpStatus.NO_CONTENT, "Deleted!", null);
    }

    @PostMapping("/{categoryId}/subcategories")
    public ApiResponse<SubCategoryResponse> createSubCategory(@PathVariable int categoryId, @Valid @RequestBody CreateSubCategoryRequest request) {
        SubCategoryResponse created = this.categoryService.createSubCategory(categoryId, request);
        return new ApiResponse<>(HttpStatus.CREATED, "Created sub category successfully!", created);
    }
}
