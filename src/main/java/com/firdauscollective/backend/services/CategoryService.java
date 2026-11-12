package com.firdauscollective.backend.services;

import com.firdauscollective.backend.core.exceptions.ResourceAlreadyExistsException;
import com.firdauscollective.backend.dtos.category.CategoryResponse;
import com.firdauscollective.backend.dtos.category.CreateCategoryRequest;
import com.firdauscollective.backend.mappers.CategoryMapper;
import com.firdauscollective.backend.models.CategoryModel;
import com.firdauscollective.backend.repositories.CategoryRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class CategoryService {
    private final CategoryRepository categoryRepository;
    private final CategoryMapper categoryMapper;

    public CategoryService(CategoryRepository categoryRepository, CategoryMapper categoryMapper) {
        this.categoryRepository = categoryRepository;
        this.categoryMapper = categoryMapper;
    }

    public CategoryResponse createCategory(CreateCategoryRequest request) {
        String normalizedName = request.name().trim().toLowerCase();

        boolean doesExists = this.categoryRepository.existsByName(normalizedName);

        if(doesExists)
            throw new ResourceAlreadyExistsException("Category already exists with this name");

        CategoryModel newCategory = new CategoryModel();
        newCategory.setName(normalizedName);

        CategoryModel savedCategory = this.categoryRepository.save(newCategory);
        return this.categoryMapper.toResponse(savedCategory);
    }

    public List<CategoryResponse> getCategories() {
        List<CategoryModel> categoryModels = this.categoryRepository.findAll();
        List<CategoryResponse> categoryResponses = new ArrayList<>();

        for(CategoryModel category: categoryModels) {
            categoryResponses.add(this.categoryMapper.toResponse(category));
        }

        return categoryResponses;
    }
}
