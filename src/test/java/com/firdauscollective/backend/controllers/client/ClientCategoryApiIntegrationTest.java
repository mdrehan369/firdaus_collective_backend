package com.firdauscollective.backend.controllers.client;

import com.firdauscollective.backend.models.CategoryModel;
import com.firdauscollective.backend.models.SubCategoryModel;
import com.firdauscollective.backend.repositories.CategoryRepository;
import com.firdauscollective.backend.repositories.SubCategoryRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ClientCategoryApiIntegrationTest {

    private static final String BASE_PATH = "/api/v1/categories";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private SubCategoryRepository subCategoryRepository;

    @Test
    void getCategories_returnsClientCategoryFields() throws Exception {
        CategoryModel category = saveCategory("beverages");
        saveSubCategory(category, "coffee");
        flushAndClear();

        mockMvc.perform(get(BASE_PATH).param("search", "BEV"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Fetched!"))
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.items[0].id").value(category.getId()))
                .andExpect(jsonPath("$.data.items[0].name").value("beverages"))
                .andExpect(jsonPath("$.data.items[0].createdAt").exists())
                .andExpect(jsonPath("$.data.items[0].subcategories").doesNotExist());
    }

    @Test
    void getCategories_filtersAndSortsByName() throws Exception {
        saveCategory("beta");
        saveCategory("alpha");
        saveCategory("gamma");
        flushAndClear();

        mockMvc.perform(get(BASE_PATH)
                        .param("search", "a")
                        .param("sortBy", "name")
                        .param("sortOrder", "ASC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(3))
                .andExpect(jsonPath("$.data.items[0].name").value("alpha"))
                .andExpect(jsonPath("$.data.items[1].name").value("beta"))
                .andExpect(jsonPath("$.data.items[2].name").value("gamma"))
                .andExpect(jsonPath("$.data.totalItems").value(3));
    }

    @Test
    void getCategories_returnsPaginationMetadata() throws Exception {
        saveCategory("alpha");
        saveCategory("beta");
        saveCategory("gamma");
        flushAndClear();

        mockMvc.perform(get(BASE_PATH)
                        .param("page", "2")
                        .param("limit", "2")
                        .param("sortBy", "name")
                        .param("sortOrder", "ASC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.page").value(2))
                .andExpect(jsonPath("$.data.limit").value(2))
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.items[0].name").value("gamma"))
                .andExpect(jsonPath("$.data.totalItems").value(3))
                .andExpect(jsonPath("$.data.totalPages").value(2))
                .andExpect(jsonPath("$.data.hasNext").value(false))
                .andExpect(jsonPath("$.data.hasPrevious").value(true));
    }

    @Test
    void openApiDocs_describeCategoryAndSubcategoryOperations() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/categories'].get.operationId").value("getClientCategories"))
                .andExpect(jsonPath("$.paths['/api/v1/categories'].get.tags[0]").value("Categories"))
                .andExpect(jsonPath("$.paths['/api/v1/categories'].get.responses['200']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/admin/categories/{categoryId}/subcategories/{subCategoryId}'].patch.operationId").value("updateSubCategory"))
                .andExpect(jsonPath("$.paths['/api/v1/admin/categories/{categoryId}/subcategories/{subCategoryId}'].patch.tags[0]").value("Admin - Categories"))
                .andExpect(jsonPath("$.paths['/api/v1/admin/categories/{categoryId}/subcategories/{subCategoryId}'].patch.responses['200']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/admin/categories/{categoryId}/subcategories/{subCategoryId}'].patch.responses['404'].content['*/*'].schema['$ref']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/admin/categories/{categoryId}/subcategories/{subCategoryId}'].patch.responses['409'].content['*/*'].schema['$ref']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/admin/categories/{categoryId}/subcategories/{subCategoryId}'].delete.operationId").value("deleteSubCategory"))
                .andExpect(jsonPath("$.paths['/api/v1/admin/categories/{categoryId}/subcategories/{subCategoryId}'].delete.tags[0]").value("Admin - Categories"))
                .andExpect(jsonPath("$.paths['/api/v1/admin/categories/{categoryId}/subcategories/{subCategoryId}'].delete.responses['204']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/admin/categories/{categoryId}/subcategories/{subCategoryId}'].delete.responses['400'].content['*/*'].schema['$ref']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/admin/categories/{categoryId}/subcategories/{subCategoryId}'].delete.responses['404'].content['*/*'].schema['$ref']").exists());
    }

    private CategoryModel saveCategory(String name) {
        CategoryModel category = new CategoryModel();
        category.setName(name);
        return this.categoryRepository.save(category);
    }

    private void saveSubCategory(CategoryModel category, String name) {
        SubCategoryModel subCategory = new SubCategoryModel();
        subCategory.setName(name);
        subCategory.setCategory(category);
        this.subCategoryRepository.save(subCategory);
    }

    private void flushAndClear() {
        this.entityManager.flush();
        this.entityManager.clear();
    }
}
