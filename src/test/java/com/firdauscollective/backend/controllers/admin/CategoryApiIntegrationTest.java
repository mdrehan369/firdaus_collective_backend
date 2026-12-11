package com.firdauscollective.backend.controllers.admin;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.firdauscollective.backend.models.ProductModel;
import com.firdauscollective.backend.repositories.CategoryRepository;
import com.firdauscollective.backend.repositories.ProductRepository;
import com.firdauscollective.backend.repositories.SubCategoryRepository;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@WithMockUser(authorities = "ADMIN")
class CategoryApiIntegrationTest {

    private static final String BASE_PATH = "/api/v1/admin/categories";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private SubCategoryRepository subCategoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void createCategory_returnsCreatedAndNormalizesName() throws Exception {
        mockMvc.perform(post(BASE_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("  Beverages  ")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Category created successfully!"))
                .andExpect(jsonPath("$.data.id").isNumber())
                .andExpect(jsonPath("$.data.name").value("beverages"));

        assertThat(categoryRepository.existsByName("beverages")).isTrue();
    }

    @Test
    void createCategory_rejectsBlankName() throws Exception {
        mockMvc.perform(post(BASE_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("   ")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Validation Error"))
                .andExpect(jsonPath("$.errors.status").value(400))
                .andExpect(jsonPath("$.errors.title").value("Invalid Request"))
                .andExpect(jsonPath("$.errors.errors.name").value("Category name is required"));
    }

    @Test
    void createCategory_rejectsMissingName() throws Exception {
        mockMvc.perform(post(BASE_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errors.errors.name").exists());
    }

    @Test
    void createCategory_rejectsTooLongName() throws Exception {
        mockMvc.perform(post(BASE_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("a".repeat(101))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.errors.name").value("Name must be between 2 and 100 characters"));
    }

    @Test
    void createCategory_rejectsDuplicateNormalizedName() throws Exception {
        createCategory("Beverages");

        mockMvc.perform(post(BASE_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("  BEVERAGES  ")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Resource Conflict"))
                .andExpect(jsonPath("$.errors.title").value("Resource Conflict"))
                .andExpect(jsonPath("$.errors.detail").value("Category already exists with this name"));
    }

    @Test
    void getCategories_returnsPagedCategoriesWithDefaults() throws Exception {
        createCategory("Beverages");

        mockMvc.perform(get(BASE_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.page").value(1))
                .andExpect(jsonPath("$.data.limit").value(10))
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.items[0].name").value("beverages"))
                .andExpect(jsonPath("$.data.totalItems").value(1))
                .andExpect(jsonPath("$.data.totalPages").value(1))
                .andExpect(jsonPath("$.data.hasNext").value(false))
                .andExpect(jsonPath("$.data.hasPrevious").value(false));
    }

    @Test
    void getCategories_filtersBySearchIgnoringCase() throws Exception {
        createCategory("beverages");
        createCategory("coffee");
        createCategory("desserts");

        mockMvc.perform(get(BASE_PATH).param("search", "COF"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.items[0].name").value("coffee"))
                .andExpect(jsonPath("$.data.totalItems").value(1));
    }

    @Test
    void getCategories_sortsByNameAscending() throws Exception {
        createCategory("beta");
        createCategory("alpha");

        mockMvc.perform(get(BASE_PATH)
                        .param("sortBy", "name")
                        .param("sortOrder", "ASC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].name").value("alpha"))
                .andExpect(jsonPath("$.data.items[1].name").value("beta"));
    }

    @Test
    void getCategories_returnsPaginationMetadata() throws Exception {
        createCategory("alpha");
        createCategory("beta");
        createCategory("gamma");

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
    void getCategories_normalizesPageAndLimit() throws Exception {
        createCategory("alpha");
        createCategory("beta");
        createCategory("gamma");

        mockMvc.perform(get(BASE_PATH)
                        .param("page", "0")
                        .param("limit", "1000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.page").value(1))
                .andExpect(jsonPath("$.data.limit").value(100))
                .andExpect(jsonPath("$.data.totalItems").value(3));
    }

    @Test
    void getCategories_fallsBackToDefaultSortForUnknownField() throws Exception {
        createCategory("beta");
        createCategory("alpha");

        mockMvc.perform(get(BASE_PATH)
                        .param("sortBy", "unknown")
                        .param("sortOrder", "ASC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalItems").value(2));
    }

    @Test
    void updateCategory_updatesAndNormalizesName() throws Exception {
        int categoryId = createCategory("beverages");

        mockMvc.perform(patch(BASE_PATH + "/" + categoryId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("  Coffee  ")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Updated!"))
                .andExpect(jsonPath("$.data.name").value("coffee"));

        assertThat(categoryRepository.existsByName("coffee")).isTrue();
        assertThat(categoryRepository.existsByName("beverages")).isFalse();
    }

    @Test
    void updateCategory_blankNameIsNoOp() throws Exception {
        int categoryId = createCategory("beverages");

        mockMvc.perform(patch(BASE_PATH + "/" + categoryId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("   ")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("beverages"));
    }

    @Test
    void updateCategory_sameNormalizedNameIsNoOp() throws Exception {
        int categoryId = createCategory("beverages");

        mockMvc.perform(patch(BASE_PATH + "/" + categoryId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("  BEVERAGES  ")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("beverages"));
    }

    @Test
    void updateCategory_returnsNotFoundForUnknownCategory() throws Exception {
        mockMvc.perform(patch(BASE_PATH + "/999999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("coffee")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Resource Not Found"))
                .andExpect(jsonPath("$.errors.title").value("Resource Not Found"))
                .andExpect(jsonPath("$.errors.detail").value("Category not found!"));
    }

    @Test
    void updateCategory_rejectsDuplicateName() throws Exception {
        int categoryId = createCategory("beverages");
        createCategory("coffee");

        mockMvc.perform(patch(BASE_PATH + "/" + categoryId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("COFFEE")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors.title").value("Resource Conflict"))
                .andExpect(jsonPath("$.errors.detail").value("Category with this name already exists!"));
    }

    @Test
    void updateCategory_rejectsTooLongName() throws Exception {
        int categoryId = createCategory("beverages");

        mockMvc.perform(patch(BASE_PATH + "/" + categoryId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("a".repeat(101))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.errors.name").value("Name must be less than 100 letters"));
    }

    @Test
    void deleteCategory_removesCategory() throws Exception {
        int categoryId = createCategory("beverages");

        mockMvc.perform(delete(BASE_PATH + "/" + categoryId))
                .andExpect(status().isNoContent());

        entityManager.flush();
        entityManager.clear();
        assertThat(categoryRepository.findById(categoryId)).isEmpty();
    }

    @Test
    void deleteCategory_returnsNotFoundForUnknownCategory() throws Exception {
        mockMvc.perform(delete(BASE_PATH + "/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors.title").value("Resource Not Found"))
                .andExpect(jsonPath("$.errors.detail").value("Category not found!"));
    }

    @Test
    void deleteCategory_cascadesToSubcategories() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");

        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(delete(BASE_PATH + "/" + categoryId))
                .andExpect(status().isNoContent());

        entityManager.flush();
        entityManager.clear();
        assertThat(subCategoryRepository.findById(subCategoryId)).isEmpty();
    }

    @Test
    void createSubCategory_returnsCreatedAndNormalizesName() throws Exception {
        int categoryId = createCategory("beverages");

        mockMvc.perform(post(BASE_PATH + "/" + categoryId + "/subcategories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("  Coffee  ")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Created sub category successfully!"))
                .andExpect(jsonPath("$.data.id").isNumber())
                .andExpect(jsonPath("$.data.name").value("coffee"));

        assertThat(subCategoryRepository.existsByNameAndCategoryId("coffee", categoryId)).isTrue();
    }

    @Test
    void createSubCategory_rejectsBlankName() throws Exception {
        int categoryId = createCategory("beverages");

        mockMvc.perform(post(BASE_PATH + "/" + categoryId + "/subcategories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("   ")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.errors.name").exists());
    }

    @Test
    void createSubCategory_rejectsTooShortName() throws Exception {
        int categoryId = createCategory("beverages");

        mockMvc.perform(post(BASE_PATH + "/" + categoryId + "/subcategories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("a")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.errors.name").value("Name must be between 2 and 50 characters"));
    }

    @Test
    void createSubCategory_returnsNotFoundForUnknownCategory() throws Exception {
        mockMvc.perform(post(BASE_PATH + "/999999/subcategories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("coffee")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors.title").value("Resource Not Found"))
                .andExpect(jsonPath("$.errors.detail").value("Category not found!"));
    }

    @Test
    void createSubCategory_rejectsDuplicateInSameCategory() throws Exception {
        int categoryId = createCategory("beverages");
        createSubCategory(categoryId, "coffee");

        mockMvc.perform(post(BASE_PATH + "/" + categoryId + "/subcategories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("  COFFEE  ")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors.title").value("Resource Conflict"))
                .andExpect(jsonPath("$.errors.detail").value("Subcategory with this name already exists in this category"));
    }

    @Test
    void createSubCategory_allowsSameNameInDifferentCategory() throws Exception {
        int beveragesId = createCategory("beverages");
        int dessertsId = createCategory("desserts");

        createSubCategory(beveragesId, "coffee");
        createSubCategory(dessertsId, "coffee");

        assertThat(subCategoryRepository.existsByNameAndCategoryId("coffee", beveragesId)).isTrue();
        assertThat(subCategoryRepository.existsByNameAndCategoryId("coffee", dessertsId)).isTrue();
    }

    @Test
    void updateSubCategory_updatesAndNormalizesName() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");

        mockMvc.perform(patch(BASE_PATH + "/" + categoryId + "/subcategories/" + subCategoryId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("  Tea  ")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Updated!"))
                .andExpect(jsonPath("$.data.id").value(subCategoryId))
                .andExpect(jsonPath("$.data.name").value("tea"));

        assertThat(subCategoryRepository.existsByNameAndCategoryId("tea", categoryId)).isTrue();
    }

    @Test
    void updateSubCategory_blankNameIsNoOp() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");

        mockMvc.perform(patch(BASE_PATH + "/" + categoryId + "/subcategories/" + subCategoryId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("   ")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("coffee"));
    }

    @Test
    void updateSubCategory_sameNormalizedNameIsNoOp() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");

        mockMvc.perform(patch(BASE_PATH + "/" + categoryId + "/subcategories/" + subCategoryId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("  COFFEE  ")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("coffee"));
    }

    @Test
    void updateSubCategory_returnsNotFoundForUnknownCategory() throws Exception {
        mockMvc.perform(patch(BASE_PATH + "/999999/subcategories/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("tea")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors.title").value("Resource Not Found"))
                .andExpect(jsonPath("$.errors.detail").value("Category not found!"));
    }

    @Test
    void updateSubCategory_returnsNotFoundForUnknownSubcategory() throws Exception {
        int categoryId = createCategory("beverages");

        mockMvc.perform(patch(BASE_PATH + "/" + categoryId + "/subcategories/999999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("tea")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors.title").value("Resource Not Found"))
                .andExpect(jsonPath("$.errors.detail").value("Subcategory not found!"));
    }

    @Test
    void updateSubCategory_rejectsDuplicateNameInSameCategory() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "tea");
        createSubCategory(categoryId, "coffee");

        mockMvc.perform(patch(BASE_PATH + "/" + categoryId + "/subcategories/" + subCategoryId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("  COFFEE  ")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors.title").value("Resource Conflict"))
                .andExpect(jsonPath("$.errors.detail").value("Subcategory with this name already exists in this category!"));
    }

    @Test
    void updateSubCategory_rejectsTooLongName() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");

        mockMvc.perform(patch(BASE_PATH + "/" + categoryId + "/subcategories/" + subCategoryId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("a".repeat(51))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.errors.name").value("Name must be less than 50 letters"));
    }

    @Test
    void deleteSubCategory_removesSubcategory() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");

        mockMvc.perform(delete(BASE_PATH + "/" + categoryId + "/subcategories/" + subCategoryId))
                .andExpect(status().isNoContent());

        entityManager.flush();
        entityManager.clear();
        assertThat(subCategoryRepository.findById(subCategoryId)).isEmpty();
    }

    @Test
    void deleteSubCategory_returnsNotFoundForUnknownCategory() throws Exception {
        mockMvc.perform(delete(BASE_PATH + "/999999/subcategories/1"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors.title").value("Resource Not Found"))
                .andExpect(jsonPath("$.errors.detail").value("Category not found!"));
    }

    @Test
    void deleteSubCategory_returnsNotFoundForUnknownSubcategory() throws Exception {
        int categoryId = createCategory("beverages");

        mockMvc.perform(delete(BASE_PATH + "/" + categoryId + "/subcategories/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors.title").value("Resource Not Found"))
                .andExpect(jsonPath("$.errors.detail").value("Sub category not found!"));
    }

    @Test
    void deleteSubCategory_rejectsSubcategoryFromAnotherCategory() throws Exception {
        int beveragesId = createCategory("beverages");
        int dessertsId = createCategory("desserts");
        int subCategoryId = createSubCategory(beveragesId, "coffee");

        mockMvc.perform(delete(BASE_PATH + "/" + dessertsId + "/subcategories/" + subCategoryId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors.title").value("Resource Not Found"))
                .andExpect(jsonPath("$.errors.detail").value("Sub category not found!"));

        assertThat(subCategoryRepository.findById(subCategoryId)).isPresent();
    }

    @Test
    void deleteSubCategory_rejectsWhenProductsExist() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");
        saveProduct(categoryId, subCategoryId);
        entityManager.flush();

        mockMvc.perform(delete(BASE_PATH + "/" + categoryId + "/subcategories/" + subCategoryId))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").value("Bad Request"))
                .andExpect(jsonPath("$.errors.detail").value("Products exists with this sub category"));

        assertThat(subCategoryRepository.findById(subCategoryId)).isPresent();
    }

    @Test
    void deleteCategory_rejectsWhenProductsExist() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");
        saveProduct(categoryId, subCategoryId);
        entityManager.flush();

        mockMvc.perform(delete(BASE_PATH + "/" + categoryId))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").value("Bad Request"))
                .andExpect(jsonPath("$.errors.detail").value("Products exists with this category"));

        assertThat(categoryRepository.findById(categoryId)).isPresent();
    }

    private int createCategory(String name) throws Exception {
        String response = mockMvc.perform(post(BASE_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(name)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return JsonPath.read(response, "$.data.id");
    }

    private int createSubCategory(int categoryId, String name) throws Exception {
        String response = mockMvc.perform(post(BASE_PATH + "/" + categoryId + "/subcategories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(name)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return JsonPath.read(response, "$.data.id");
    }

    private void saveProduct(int categoryId, int subCategoryId) {
        ProductModel product = new ProductModel();
        product.setTitle("product-" + UUID.randomUUID().toString().substring(0, 8));
        product.setSlug(UUID.randomUUID().toString().replace("-", "").substring(0, 12));
        product.setIsPublished(true);
        product.setDetails("Product for category deletion guard");
        product.setMinPrice(100);
        product.setCategory(categoryRepository.findById(categoryId).orElseThrow());
        product.setSubCategory(subCategoryRepository.findById(subCategoryId).orElseThrow());
        productRepository.save(product);
    }

    private String json(String name) throws Exception {
        return objectMapper.writeValueAsString(Map.of("name", name));
    }
}
