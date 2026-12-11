package com.firdauscollective.backend.services;

import com.firdauscollective.backend.core.exceptions.BadRequestException;
import com.firdauscollective.backend.core.exceptions.ResourceAlreadyExistsException;
import com.firdauscollective.backend.core.exceptions.ResourceNotFoundException;
import com.firdauscollective.backend.dtos.category.CategoryResponse;
import com.firdauscollective.backend.dtos.category.ClientCategoryResponse;
import com.firdauscollective.backend.dtos.category.CreateCategoryRequest;
import com.firdauscollective.backend.dtos.category.UpdateCategoryRequest;
import com.firdauscollective.backend.dtos.common.PagedResponse;
import com.firdauscollective.backend.dtos.common.PaginationRequest;
import com.firdauscollective.backend.dtos.subcategory.CreateSubCategoryRequest;
import com.firdauscollective.backend.dtos.subcategory.SubCategoryResponse;
import com.firdauscollective.backend.dtos.subcategory.UpdateSubCategoryRequest;
import com.firdauscollective.backend.mappers.CategoryMapper;
import com.firdauscollective.backend.models.CategoryModel;
import com.firdauscollective.backend.models.SubCategoryModel;
import com.firdauscollective.backend.repositories.CategoryRepository;
import com.firdauscollective.backend.repositories.ProductRepository;
import com.firdauscollective.backend.repositories.SubCategoryRepository;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
public class CategoryService {
    private final CategoryRepository categoryRepository;
    private final SubCategoryRepository subCategoryRepository;
    private final ProductRepository productRepository;
    private final CategoryMapper categoryMapper;
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("name", "createdAt");
    private static final String DEFAULT_SORT_FIELD = "createdAt";

    public CategoryService(CategoryRepository categoryRepository, SubCategoryRepository subCategoryRepository, ProductRepository productRepository, CategoryMapper categoryMapper) {
        this.categoryRepository = categoryRepository;
        this.subCategoryRepository = subCategoryRepository;
        this.productRepository = productRepository;
        this.categoryMapper = categoryMapper;
    }

    @Transactional
    public CategoryResponse createCategory(CreateCategoryRequest request) {
        String normalizedName = request.name().trim().toLowerCase();
        if(normalizedName.isBlank())
            throw new BadRequestException("No name provided!");

        boolean doesExists = this.categoryRepository.existsByName(normalizedName);

        if(doesExists)
            throw new ResourceAlreadyExistsException("Category already exists with this name");

        CategoryModel newCategory = new CategoryModel();
        newCategory.setName(normalizedName);

        CategoryModel savedCategory = this.categoryRepository.save(newCategory);
        return this.categoryMapper.toResponse(savedCategory);
    }

    public PagedResponse<CategoryResponse> getCategories(PaginationRequest pagination) {
        String search = pagination.search();

        Page<CategoryModel> categoryPage = this.categoryRepository.findByNameContainingIgnoreCase(search, pagination.toPageable(ALLOWED_SORT_FIELDS, DEFAULT_SORT_FIELD));
        List<CategoryResponse> items = categoryPage.getContent()
                .stream()
                .map(categoryMapper::toResponse)
                .toList();

        return new PagedResponse<>(
                items,
                pagination.page(),
                pagination.limit(),
                categoryPage.getTotalElements(),
                categoryPage.getTotalPages(),
                categoryPage.hasNext(),
                categoryPage.hasPrevious()
        );
    }

    @Transactional
    public void deleteCategory(int categoryId) {
        Optional<CategoryModel> category = this.categoryRepository.findById(categoryId);
        if(category.isEmpty())
            throw new ResourceNotFoundException("Category not found!");

        boolean doesProductsExists = this.productRepository.existsByCategory_Id(categoryId);
        if(doesProductsExists) throw new BadRequestException("Products exists with this category");

        this.categoryRepository.delete(category.get());
    }

    @Transactional
    public CategoryResponse updateCategory(int categoryId, UpdateCategoryRequest request) {
        Optional<CategoryModel> categoryExists = this.categoryRepository.findById(categoryId);
        if(categoryExists.isEmpty())
            throw new ResourceNotFoundException("Category not found!");

        CategoryModel category = categoryExists.get();
        String normalizedName = request.name().trim().toLowerCase();
        if(normalizedName.isBlank() || normalizedName.equals(category.getName())) return this.categoryMapper.toResponse(category);

        boolean categoryExistsWithNewName = this.categoryRepository.existsByName(normalizedName);
        if(categoryExistsWithNewName) throw new ResourceAlreadyExistsException("Category with this name already exists!");

        category.setName(normalizedName);
        CategoryModel updated = this.categoryRepository.save(category);
        return this.categoryMapper.toResponse(updated);
    }


    @Transactional
    public SubCategoryResponse updateSubCategory(int categoryId, int subCategoryId, UpdateSubCategoryRequest request) {
        Optional<CategoryModel> categoryExists = this.categoryRepository.findById(categoryId);
        if(categoryExists.isEmpty())
            throw new ResourceNotFoundException("Category not found!");

        SubCategoryModel subCategory = this.subCategoryRepository.findById(subCategoryId)
                .filter(sc -> sc.getCategory().getId() == categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Subcategory not found!"));

        String normalizedName = request.name().trim().toLowerCase();
        if(normalizedName.isBlank() || normalizedName.equals(subCategory.getName())) return this.categoryMapper.toResponse(subCategory);

        boolean subcategoryExistsWithNewName = this.subCategoryRepository.existsByNameAndCategoryId(normalizedName, categoryId);
        if(subcategoryExistsWithNewName) throw new ResourceAlreadyExistsException("Subcategory with this name already exists in this category!");

        subCategory.setName(normalizedName);
        SubCategoryModel updated = this.subCategoryRepository.save(subCategory);
        return this.categoryMapper.toResponse(updated);
    }

    @Transactional
    public SubCategoryResponse createSubCategory(int categoryId, CreateSubCategoryRequest request) {
        String normalizedName = request.name().trim().toLowerCase();

        if(normalizedName.isBlank())
            throw new BadRequestException("No name provided!");

        Optional<CategoryModel> category = this.categoryRepository.findById(categoryId);
        if(category.isEmpty())
            throw new ResourceNotFoundException("Category not found!");

        boolean doesExists = this.subCategoryRepository.existsByNameAndCategoryId(normalizedName, categoryId);
        if(doesExists)
            throw new ResourceAlreadyExistsException("Subcategory with this name already exists in this category");

        SubCategoryModel subCategory = new SubCategoryModel();
        subCategory.setName(normalizedName);
        subCategory.setCategory(category.get());

        SubCategoryModel savedSubCategory = this.subCategoryRepository.save(subCategory);

        return this.categoryMapper.toResponse(savedSubCategory);
    }

    @Transactional
    public void deleteSubCategory(int categoryId, int subCategoryId) {
        Optional<CategoryModel> categoryExists = this.categoryRepository.findById(categoryId);
        if(categoryExists.isEmpty())
            throw new ResourceNotFoundException("Category not found!");

        SubCategoryModel subcategory = this.subCategoryRepository.findById(subCategoryId)
                .filter(sc -> sc.getCategory().getId() == categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Sub category not found!"));

        boolean doesProductsExists = this.productRepository.existsBySubCategory_Id(subCategoryId);
        if(doesProductsExists) throw new BadRequestException("Products exists with this sub category");

        this.subCategoryRepository.delete(subcategory);
    }

    public PagedResponse<ClientCategoryResponse> getClientCategories(PaginationRequest pagination) {
        String search = pagination.search();

        Page<CategoryModel> categoryPage = this.categoryRepository.findByNameContainingIgnoreCase(search, pagination.toPageable(ALLOWED_SORT_FIELDS, DEFAULT_SORT_FIELD));
        List<ClientCategoryResponse> items = categoryPage.getContent()
                .stream()
                .map(categoryMapper::toClientResponse)
                .toList();

        return new PagedResponse<>(
                items,
                pagination.page(),
                pagination.limit(),
                categoryPage.getTotalElements(),
                categoryPage.getTotalPages(),
                categoryPage.hasNext(),
                categoryPage.hasPrevious()
        );
    }
}
