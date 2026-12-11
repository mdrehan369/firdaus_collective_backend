package com.firdauscollective.backend.services;

import com.firdauscollective.backend.core.exceptions.BadRequestException;
import com.firdauscollective.backend.core.exceptions.ResourceAlreadyExistsException;
import com.firdauscollective.backend.core.exceptions.ResourceNotFoundException;
import com.firdauscollective.backend.dtos.category.CategoryResponse;
import com.firdauscollective.backend.dtos.category.CreateCategoryRequest;
import com.firdauscollective.backend.dtos.category.UpdateCategoryRequest;
import com.firdauscollective.backend.dtos.common.PagedResponse;
import com.firdauscollective.backend.dtos.common.PaginationRequest;
import com.firdauscollective.backend.dtos.subcategory.CreateSubCategoryRequest;
import com.firdauscollective.backend.dtos.subcategory.SubCategoryResponse;
import com.firdauscollective.backend.mappers.CategoryMapper;
import com.firdauscollective.backend.models.CategoryModel;
import com.firdauscollective.backend.models.SubCategoryModel;
import com.firdauscollective.backend.repositories.CategoryRepository;
import com.firdauscollective.backend.repositories.ProductRepository;
import com.firdauscollective.backend.repositories.SubCategoryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private SubCategoryRepository subCategoryRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryMapper categoryMapper;

    @InjectMocks
    private CategoryService categoryService;

    @Test
    void createCategory_normalizesNameAndSaves() {
        CreateCategoryRequest request = new CreateCategoryRequest("  BEVERAGES  ");
        CategoryResponse expected = new CategoryResponse(1, "beverages", null, List.of());

        when(categoryRepository.existsByName("beverages")).thenReturn(false);
        when(categoryRepository.save(any(CategoryModel.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(categoryMapper.toResponse(any(CategoryModel.class))).thenReturn(expected);

        CategoryResponse result = categoryService.createCategory(request);

        assertThat(result).isSameAs(expected);
        ArgumentCaptor<CategoryModel> captor = ArgumentCaptor.forClass(CategoryModel.class);
        verify(categoryRepository).save(captor.capture());
        assertThat(captor.getValue().getName()).isEqualTo("beverages");
    }

    @Test
    void createCategory_rejectsBlankName() {
        assertThatThrownBy(() -> categoryService.createCategory(new CreateCategoryRequest("   ")))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("No name provided!");

        verifyNoInteractions(categoryRepository, categoryMapper);
    }

    @Test
    void createCategory_rejectsDuplicateName() {
        when(categoryRepository.existsByName("beverages")).thenReturn(true);

        assertThatThrownBy(() -> categoryService.createCategory(new CreateCategoryRequest("  BEVERAGES  ")))
                .isInstanceOf(ResourceAlreadyExistsException.class)
                .hasMessage("Category already exists with this name");

        verify(categoryRepository, never()).save(any());
        verifyNoInteractions(categoryMapper);
    }

    @Test
    void getCategories_mapsPageAndPassesPageable() {
        PaginationRequest pagination = new PaginationRequest(1, 10, "cof", "name", null);
        CategoryModel model = new CategoryModel();
        model.setName("coffee");
        CategoryResponse response = new CategoryResponse(1, "coffee", null, List.of());
        Page<CategoryModel> page = new PageImpl<>(List.of(model), PageRequest.of(0, 10), 1);

        when(categoryRepository.findByNameContainingIgnoreCase(eq("cof"), any(Pageable.class)))
                .thenReturn(page);
        when(categoryMapper.toResponse(model)).thenReturn(response);

        PagedResponse<CategoryResponse> result = categoryService.getCategories(pagination);

        assertThat(result.items()).containsExactly(response);
        assertThat(result.page()).isEqualTo(1);
        assertThat(result.limit()).isEqualTo(10);
        assertThat(result.totalItems()).isEqualTo(1);
        assertThat(result.totalPages()).isEqualTo(1);
        assertThat(result.hasNext()).isFalse();
        assertThat(result.hasPrevious()).isFalse();

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(categoryRepository).findByNameContainingIgnoreCase(eq("cof"), pageableCaptor.capture());
        Pageable pageable = pageableCaptor.getValue();
        assertThat(pageable.getPageNumber()).isZero();
        assertThat(pageable.getPageSize()).isEqualTo(10);
        assertThat(pageable.getSort().getOrderFor("name")).isNotNull();
        assertThat(pageable.getSort().getOrderFor("name").getDirection()).isEqualTo(Sort.Direction.DESC);
    }

    @Test
    void getCategories_blankSearchUsesContainingQuery() {
        PaginationRequest pagination = new PaginationRequest(1, 10, "", "createdAt", null);
        Page<CategoryModel> page = new PageImpl<>(List.of(), PageRequest.of(0, 10), 0);

        when(categoryRepository.findByNameContainingIgnoreCase(eq(""), any(Pageable.class))).thenReturn(page);

        PagedResponse<CategoryResponse> result = categoryService.getCategories(pagination);

        assertThat(result.items()).isEmpty();
        assertThat(result.totalItems()).isZero();
        verify(categoryRepository).findByNameContainingIgnoreCase(eq(""), any(Pageable.class));
    }

    @Test
    void updateCategory_returnsNotFound() {
        when(categoryRepository.findById(99)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.updateCategory(99, new UpdateCategoryRequest("coffee")))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Category not found!");

        verify(categoryRepository, never()).save(any());
        verifyNoInteractions(categoryMapper);
    }

    @Test
    void updateCategory_blankNameIsNoOp() {
        CategoryModel existing = category("beverages");
        CategoryResponse expected = new CategoryResponse(1, "beverages", null, List.of());

        when(categoryRepository.findById(1)).thenReturn(Optional.of(existing));
        when(categoryMapper.toResponse(existing)).thenReturn(expected);

        CategoryResponse result = categoryService.updateCategory(1, new UpdateCategoryRequest("   "));

        assertThat(result).isSameAs(expected);
        assertThat(existing.getName()).isEqualTo("beverages");
        verify(categoryRepository, never()).existsByName(anyString());
        verify(categoryRepository, never()).save(any());
    }

    @Test
    void updateCategory_sameNormalizedNameIsNoOp() {
        CategoryModel existing = category("coffee");
        CategoryResponse expected = new CategoryResponse(1, "coffee", null, List.of());

        when(categoryRepository.findById(1)).thenReturn(Optional.of(existing));
        when(categoryMapper.toResponse(existing)).thenReturn(expected);

        CategoryResponse result = categoryService.updateCategory(1, new UpdateCategoryRequest("  COFFEE  "));

        assertThat(result).isSameAs(expected);
        assertThat(existing.getName()).isEqualTo("coffee");
        verify(categoryRepository, never()).existsByName(anyString());
        verify(categoryRepository, never()).save(any());
    }

    @Test
    void updateCategory_rejectsDuplicateName() {
        CategoryModel existing = category("beverages");

        when(categoryRepository.findById(1)).thenReturn(Optional.of(existing));
        when(categoryRepository.existsByName("coffee")).thenReturn(true);

        assertThatThrownBy(() -> categoryService.updateCategory(1, new UpdateCategoryRequest("  COFFEE  ")))
                .isInstanceOf(ResourceAlreadyExistsException.class)
                .hasMessage("Category with this name already exists!");

        verify(categoryRepository, never()).save(any());
        verifyNoInteractions(categoryMapper);
    }

    @Test
    void updateCategory_updatesNameAndSaves() {
        CategoryModel existing = category("beverages");
        CategoryResponse expected = new CategoryResponse(1, "coffee", null, List.of());

        when(categoryRepository.findById(1)).thenReturn(Optional.of(existing));
        when(categoryRepository.existsByName("coffee")).thenReturn(false);
        when(categoryRepository.save(existing)).thenReturn(existing);
        when(categoryMapper.toResponse(existing)).thenReturn(expected);

        CategoryResponse result = categoryService.updateCategory(1, new UpdateCategoryRequest("  COFFEE  "));

        assertThat(result).isSameAs(expected);
        assertThat(existing.getName()).isEqualTo("coffee");
        verify(categoryRepository).save(existing);
    }

    @Test
    void deleteCategory_returnsNotFound() {
        when(categoryRepository.findById(99)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.deleteCategory(99))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Category not found!");

        verify(categoryRepository, never()).delete(any());
    }

    @Test
    void deleteCategory_deletesExistingCategory() {
        CategoryModel existing = category("beverages");
        when(categoryRepository.findById(1)).thenReturn(Optional.of(existing));

        categoryService.deleteCategory(1);

        verify(categoryRepository).delete(existing);
    }

    @Test
    void createSubCategory_rejectsBlankName() {
        assertThatThrownBy(() -> categoryService.createSubCategory(1, new CreateSubCategoryRequest("   ")))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("No name provided!");

        verifyNoInteractions(categoryRepository, subCategoryRepository, categoryMapper);
    }

    @Test
    void createSubCategory_returnsNotFoundWhenCategoryMissing() {
        when(categoryRepository.findById(99)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.createSubCategory(99, new CreateSubCategoryRequest("coffee")))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Category not found!");

        verifyNoInteractions(subCategoryRepository, categoryMapper);
    }

    @Test
    void createSubCategory_rejectsDuplicateInSameCategory() {
        CategoryModel category = category("beverages");

        when(categoryRepository.findById(1)).thenReturn(Optional.of(category));
        when(subCategoryRepository.existsByNameAndCategoryId("coffee", 1)).thenReturn(true);

        assertThatThrownBy(() -> categoryService.createSubCategory(1, new CreateSubCategoryRequest("  COFFEE  ")))
                .isInstanceOf(ResourceAlreadyExistsException.class)
                .hasMessage("Subcategory with this name already exists in this category");

        verify(subCategoryRepository, never()).save(any());
        verifyNoInteractions(categoryMapper);
    }

    @Test
    void createSubCategory_normalizesNameAndLinksCategory() {
        CategoryModel category = category("beverages");
        SubCategoryResponse expected = new SubCategoryResponse(1, "coffee", null);

        when(categoryRepository.findById(1)).thenReturn(Optional.of(category));
        when(subCategoryRepository.existsByNameAndCategoryId("coffee", 1)).thenReturn(false);
        when(subCategoryRepository.save(any(SubCategoryModel.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(categoryMapper.toResponse(any(SubCategoryModel.class))).thenReturn(expected);

        SubCategoryResponse result = categoryService.createSubCategory(
                1, new CreateSubCategoryRequest("  COFFEE  "));

        assertThat(result).isSameAs(expected);
        ArgumentCaptor<SubCategoryModel> captor = ArgumentCaptor.forClass(SubCategoryModel.class);
        verify(subCategoryRepository).save(captor.capture());
        assertThat(captor.getValue().getName()).isEqualTo("coffee");
        assertThat(captor.getValue().getCategory()).isSameAs(category);
    }

    private CategoryModel category(String name) {
        CategoryModel category = new CategoryModel();
        category.setName(name);
        return category;
    }
}
