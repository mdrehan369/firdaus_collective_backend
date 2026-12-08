package com.firdauscollective.backend.controllers.admin;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.firdauscollective.backend.core.ImageKitHelper;
import com.firdauscollective.backend.dtos.common.PaginationRequest;
import com.firdauscollective.backend.models.AssetModel;
import com.firdauscollective.backend.models.CategoryModel;
import com.firdauscollective.backend.models.ProductAssetModel;
import com.firdauscollective.backend.models.ProductColorModel;
import com.firdauscollective.backend.models.ProductModel;
import com.firdauscollective.backend.models.ProductVariantModel;
import com.firdauscollective.backend.models.SubCategoryModel;
import com.firdauscollective.backend.repositories.AssetRepository;
import com.firdauscollective.backend.repositories.CategoryRepository;
import com.firdauscollective.backend.repositories.ProductAssetRepository;
import com.firdauscollective.backend.repositories.ProductColorRepository;
import com.firdauscollective.backend.repositories.ProductRepository;
import com.firdauscollective.backend.repositories.ProductVariantRepository;
import com.firdauscollective.backend.repositories.SubCategoryRepository;
import com.firdauscollective.backend.utils.enums.AssetType;
import com.firdauscollective.backend.utils.enums.ProductSizeUnit;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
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
class ProductApiIntegrationTest {

    private static final String BASE_PATH = "/api/v1/admin/products";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private SubCategoryRepository subCategoryRepository;

    @Autowired
    private AssetRepository assetRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ProductAssetRepository productAssetRepository;

    @Autowired
    private ProductVariantRepository productVariantRepository;

    @Autowired
    private ProductColorRepository productColorRepository;

    @MockitoBean
    private ImageKitHelper imageKitHelper;

    @Test
    void createProduct_returnsCreatedWithNestedDataAndComputedMinPrice() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");
        Long assetId = saveAsset("primary-" + UUID.randomUUID(), AssetType.IMAGE, false);

        Map<String, Object> request = productRequest(categoryId, subCategoryId, List.of(assetId), assetId, "Arabica Beans");
        request.put("variants", List.of(
                variant(50000, 60000, 10F, ProductSizeUnit.CM),
                variant(45000, 50000, 20F, ProductSizeUnit.CM)
        ));

        String response = mockMvc.perform(post(BASE_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Created!"))
                .andExpect(jsonPath("$.data.id").isNumber())
                .andExpect(jsonPath("$.data.title").value("Arabica Beans"))
                .andExpect(jsonPath("$.data.slug").isString())
                .andExpect(jsonPath("$.data.category.id").value(categoryId))
                .andExpect(jsonPath("$.data.subCategory.id").value(subCategoryId))
                .andExpect(jsonPath("$.data.productVariants.length()").value(2))
                .andExpect(jsonPath("$.data.productColors.length()").value(1))
                .andExpect(jsonPath("$.data.productAssets.length()").value(1))
                .andReturn().getResponse().getContentAsString();

        long productId = jsonLong(response, "$.data.id");
        assertThat(productRepository.findById(productId).orElseThrow().getMinPrice()).isEqualTo(45000);

        List<ProductAssetModel> productAssets = productAssetRepository.findByAsset_IdIn(List.of(assetId));
        assertThat(productAssets).hasSize(1);
        assertThat(productAssets.get(0).getIsPrimary()).isTrue();
    }

    @Test
    void createProduct_rejectsInvalidTitle() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");
        Long assetId = saveAsset("asset-" + UUID.randomUUID(), AssetType.IMAGE, false);

        Map<String, Object> request = productRequest(categoryId, subCategoryId, List.of(assetId), assetId, "A");

        mockMvc.perform(post(BASE_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Validation Error"))
                .andExpect(jsonPath("$.errors.status").value(400))
                .andExpect(jsonPath("$.errors.errors.title").value("Title of the product should be in between 2 and 100 letters!"));
    }

    @Test
    void createProduct_rejectsDuplicateAssetIds() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");
        Long assetId = saveAsset("asset-" + UUID.randomUUID(), AssetType.IMAGE, false);

        Map<String, Object> request = productRequest(categoryId, subCategoryId, List.of(assetId, assetId), assetId, "Arabica Beans");

        mockMvc.perform(post(BASE_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.errors.variantsUnique").doesNotExist())
                .andExpect(jsonPath("$.errors.errors.productAssetIdsUnique").value("Duplicate product assets not allowed!"));
    }

    @Test
    void createProduct_rejectsMissingCategory() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");
        Long assetId = saveAsset("asset-" + UUID.randomUUID(), AssetType.IMAGE, false);

        Map<String, Object> request = productRequest(9999, subCategoryId, List.of(assetId), assetId, "Arabica Beans");

        mockMvc.perform(post(BASE_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Resource Not Found"))
                .andExpect(jsonPath("$.errors.detail").value("No category found"));
    }

    @Test
    void createProduct_rejectsSubCategoryFromAnotherCategory() throws Exception {
        int categoryId = createCategory("beverages");
        int otherCategoryId = createCategory("snacks");
        int subCategoryId = createSubCategory(categoryId, "coffee");
        Long assetId = saveAsset("asset-" + UUID.randomUUID(), AssetType.IMAGE, false);

        Map<String, Object> request = productRequest(otherCategoryId, subCategoryId, List.of(assetId), assetId, "Arabica Beans");

        mockMvc.perform(post(BASE_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.detail").value("This subcategory does not belong to this category"));
    }

    @Test
    void createProduct_rejectsDuplicateTitle() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");
        Long assetId = saveAsset("asset-" + UUID.randomUUID(), AssetType.IMAGE, false);

        createProduct(categoryId, subCategoryId, assetId, "Arabica Beans");

        Long otherAssetId = saveAsset("asset-" + UUID.randomUUID(), AssetType.IMAGE, false);
        Map<String, Object> request = productRequest(categoryId, subCategoryId, List.of(otherAssetId), otherAssetId, "Arabica Beans");

        mockMvc.perform(post(BASE_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Resource Conflict"))
                .andExpect(jsonPath("$.errors.detail").value("Product with this title already exists!"));
    }

    @Test
    void createProduct_rejectsAlreadyAssignedAsset() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");
        Long assetId = saveAsset("asset-" + UUID.randomUUID(), AssetType.IMAGE, true);

        Map<String, Object> request = productRequest(categoryId, subCategoryId, List.of(assetId), assetId, "Arabica Beans");

        mockMvc.perform(post(BASE_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors.status").value(409));
    }

    @Test
    void getProducts_returnsPublishedProductsWithCountsSearchAndPrimaryImage() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");
        String imageFileId = "image-" + UUID.randomUUID();
        Long imageAssetId = saveAsset(imageFileId, AssetType.IMAGE, false);
        ProductModel first = saveProduct("Alpha Beans", true, categoryId, subCategoryId, imageAssetId, 100, 200);

        Long secondAssetId = saveAsset("other-" + UUID.randomUUID(), AssetType.VIDEO, false);
        saveProduct("Beta Beans", true, categoryId, subCategoryId, secondAssetId, 300);
        saveProduct("Hidden Beans", false, categoryId, subCategoryId, imageAssetId, 400);
        flushAndClear();

        mockMvc.perform(get(BASE_PATH)
                        .param("search", "ALPHA")
                        .param("sortBy", "title")
                        .param("sortOrder", "ASC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.items[0].id").value(first.getId()))
                .andExpect(jsonPath("$.data.items[0].minPrice").value(100))
                .andExpect(jsonPath("$.data.items[0].variantCount").value(2))
                .andExpect(jsonPath("$.data.items[0].colorCount").value(2))
                .andExpect(jsonPath("$.data.items[0].imageUrl").value("https://cdn.test/" + imageFileId))
                .andExpect(jsonPath("$.data.totalItems").value(1));

        mockMvc.perform(get(BASE_PATH)
                        .param("page", "1")
                        .param("limit", "1")
                        .param("sortBy", "title")
                        .param("sortOrder", "ASC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.page").value(1))
                .andExpect(jsonPath("$.data.limit").value(1))
                .andExpect(jsonPath("$.data.totalItems").value(2))
                .andExpect(jsonPath("$.data.totalPages").value(2))
                .andExpect(jsonPath("$.data.hasNext").value(true))
                .andExpect(jsonPath("$.data.hasPrevious").value(false));

        mockMvc.perform(get(BASE_PATH).param("search", "missing"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(0))
                .andExpect(jsonPath("$.data.totalItems").value(0));
    }

    @Test
    void getProducts_returnsNullImageUrlWhenNoPrimaryImageIsAttached() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");
        saveProduct("No Image", true, categoryId, subCategoryId, null, 100);
        flushAndClear();

        mockMvc.perform(get(BASE_PATH).param("search", "No Image"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.items[0].imageUrl").doesNotExist());
    }

    @Test
    void getProductById_returnsFullProductAndUnpublishedProducts() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");
        Long assetId = saveAsset("asset-" + UUID.randomUUID(), AssetType.IMAGE, false);
        ProductModel product = saveProduct("Arabica Beans", false, categoryId, subCategoryId, assetId, 100);
        flushAndClear();

        mockMvc.perform(get(BASE_PATH + "/" + product.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(product.getId()))
                .andExpect(jsonPath("$.data.subCategory.name").value("coffee"))
                .andExpect(jsonPath("$.data.productVariants.length()").value(1))
                .andExpect(jsonPath("$.data.productColors.length()").value(2))
                .andExpect(jsonPath("$.data.productAssets.length()").value(1))
                .andExpect(jsonPath("$.data.createdAt").exists());

        mockMvc.perform(get(BASE_PATH + "/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors.detail").value("Product not found!"));
    }

    @Test
    void updateProduct_appliesPartialUpdatesAndKeepsSubCategoryInResponse() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");
        Long assetId = saveAsset("asset-" + UUID.randomUUID(), AssetType.IMAGE, false);
        ProductModel product = saveProduct("Arabica Beans", true, categoryId, subCategoryId, assetId, 100);

        Map<String, Object> request = Map.of(
                "details", "Updated details",
                "isPublished", false,
                "subCategoryId", subCategoryId
        );

        mockMvc.perform(patch(BASE_PATH + "/" + product.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Updated!"))
                .andExpect(jsonPath("$.data.details").value("Updated details"))
                .andExpect(jsonPath("$.data.subCategory.id").value(subCategoryId))
                .andExpect(jsonPath("$.data.subCategory.name").value("coffee"));

        flushAndClear();
        ProductModel updated = productRepository.findById(product.getId()).orElseThrow();
        assertThat(updated.getIsPublished()).isFalse();
        assertThat(updated.getDetails()).isEqualTo("Updated details");
    }

    @Test
    void updateProduct_rejectsMismatchedSubCategory() throws Exception {
        int categoryId = createCategory("beverages");
        int otherCategoryId = createCategory("snacks");
        int subCategoryId = createSubCategory(categoryId, "coffee");
        Long assetId = saveAsset("asset-" + UUID.randomUUID(), AssetType.IMAGE, false);
        ProductModel product = saveProduct("Arabica Beans", true, categoryId, subCategoryId, assetId, 100);

        mockMvc.perform(patch(BASE_PATH + "/" + product.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("categoryId", otherCategoryId))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.detail").value("This subcategory does not belongs to this category"));
    }

    @Test
    void updateProduct_rejectsDuplicateTitle() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");
        Long assetId = saveAsset("asset-" + UUID.randomUUID(), AssetType.IMAGE, false);
        ProductModel product = saveProduct("Arabica Beans", true, categoryId, subCategoryId, assetId, 100);
        saveProduct("Robusta Beans", true, categoryId, subCategoryId, assetId, 200);

        mockMvc.perform(patch(BASE_PATH + "/" + product.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("title", "Robusta Beans"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors.detail").value("Product already exists with this title!"));
    }

    @Test
    void updateProductVariant_updatesPriceAndRecalculatesProductMinPrice() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");
        Long assetId = saveAsset("asset-" + UUID.randomUUID(), AssetType.IMAGE, false);
        ProductModel product = saveProduct("Arabica Beans", true, categoryId, subCategoryId, assetId, 100, 200);
        ProductVariantModel variant = productVariantRepository.findAll().stream()
                .filter(v -> v.getProduct().getId().equals(product.getId()) && v.getPrice() == 100)
                .findFirst()
                .orElseThrow();

        Map<String, Object> request = Map.of("price", 50, "stock", 12);

        mockMvc.perform(patch(BASE_PATH + "/" + product.getId() + "/variants/" + variant.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.price").value(50))
                .andExpect(jsonPath("$.data.stock").value(12));

        flushAndClear();
        assertThat(productRepository.findById(product.getId()).orElseThrow().getMinPrice()).isEqualTo(50);
    }

    @Test
    void updateProductVariant_rejectsDuplicateSizeAndUnitWithinProduct() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");
        Long assetId = saveAsset("asset-" + UUID.randomUUID(), AssetType.IMAGE, false);
        ProductModel product = saveProduct("Arabica Beans", true, categoryId, subCategoryId, assetId, 100, 200);
        List<ProductVariantModel> variants = productVariantRepository.findAll().stream()
                .filter(v -> v.getProduct().getId().equals(product.getId()))
                .toList();
        ProductVariantModel target = variants.stream().filter(v -> v.getSize() == 200F).findFirst().orElseThrow();

        mockMvc.perform(patch(BASE_PATH + "/" + product.getId() + "/variants/" + target.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("size", 100F))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors.detail").value("Variant with this size and unit already exists!"));
    }

    @Test
    void updateProductVariant_rejectsVariantFromAnotherProduct() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");
        Long assetId = saveAsset("asset-" + UUID.randomUUID(), AssetType.IMAGE, false);
        ProductModel first = saveProduct("Arabica Beans", true, categoryId, subCategoryId, assetId, 100);
        ProductModel second = saveProduct("Robusta Beans", true, categoryId, subCategoryId, assetId, 200);
        ProductVariantModel variant = productVariantRepository.findAll().stream()
                .filter(v -> v.getProduct().getId().equals(second.getId()))
                .findFirst()
                .orElseThrow();

        mockMvc.perform(patch(BASE_PATH + "/" + first.getId() + "/variants/" + variant.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("stock", 5))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.detail").value("This variant does not belongs to this product"));
    }

    @Test
    void updateProductColor_updatesLabelAndRejectsDuplicateColor() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");
        Long assetId = saveAsset("asset-" + UUID.randomUUID(), AssetType.IMAGE, false);
        ProductModel product = saveProduct("Arabica Beans", true, categoryId, subCategoryId, assetId, 100);
        List<ProductColorModel> colors = productColorRepository.findByProduct_Id(product.getId());
        ProductColorModel first = colors.get(0);
        ProductColorModel second = colors.get(1);

        mockMvc.perform(patch(BASE_PATH + "/" + product.getId() + "/colors/" + first.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("label", "Light Brown"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.label").value("Light Brown"))
                .andExpect(jsonPath("$.data.color").value(first.getColor()));

        mockMvc.perform(patch(BASE_PATH + "/" + product.getId() + "/colors/" + first.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("color", second.getColor()))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors.detail").value("Product color with this color already exists!"));
    }

    @Test
    void updateProductColor_returnsNotFoundForUnknownColor() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");
        Long assetId = saveAsset("asset-" + UUID.randomUUID(), AssetType.IMAGE, false);
        ProductModel product = saveProduct("Arabica Beans", true, categoryId, subCategoryId, assetId, 100);

        mockMvc.perform(patch(BASE_PATH + "/" + product.getId() + "/colors/999999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("label", "Brown"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors.detail").value("Product Color not found!"));
    }

    @Test
    void updateProductColor_rejectsColorFromAnotherProduct() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");
        Long assetId = saveAsset("asset-" + UUID.randomUUID(), AssetType.IMAGE, false);
        ProductModel first = saveProduct("Arabica Beans", true, categoryId, subCategoryId, assetId, 100);
        ProductModel second = saveProduct("Robusta Beans", true, categoryId, subCategoryId, assetId, 200);
        ProductColorModel color = productColorRepository.findByProduct_Id(second.getId()).get(0);

        mockMvc.perform(patch(BASE_PATH + "/" + first.getId() + "/colors/" + color.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("label", "Brown"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.detail").value("This color does not belongs to this product"));
    }

    @Test
    void updateProductColor_allowsEmptyBodyAsNoOp() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");
        Long assetId = saveAsset("asset-" + UUID.randomUUID(), AssetType.IMAGE, false);
        ProductModel product = saveProduct("Arabica Beans", true, categoryId, subCategoryId, assetId, 100);
        ProductColorModel color = productColorRepository.findByProduct_Id(product.getId()).get(0);

        mockMvc.perform(patch(BASE_PATH + "/" + product.getId() + "/colors/" + color.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.color").value(color.getColor()))
                .andExpect(jsonPath("$.data.label").value(color.getLabel()));
    }

    @Test
    void addProductAssets_attachesAssetsAndMarksThemAssigned() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");
        ProductModel product = saveProduct("Arabica Beans", true, categoryId, subCategoryId, null, 100);
        String firstFileId = "first-" + UUID.randomUUID();
        Long firstAssetId = saveAsset(firstFileId, AssetType.IMAGE, false);
        Long secondAssetId = saveAsset("second-" + UUID.randomUUID(), AssetType.IMAGE, false);

        mockMvc.perform(post(BASE_PATH + "/" + product.getId() + "/assets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("assetIds", List.of(firstAssetId, secondAssetId)))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Added!"))
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].asset.id").value(firstAssetId))
                .andExpect(jsonPath("$.data[1].asset.id").value(secondAssetId));

        assertThat(assetRepository.findById(firstAssetId).orElseThrow().getIsAssigned()).isTrue();
        assertThat(assetRepository.findById(secondAssetId).orElseThrow().getIsAssigned()).isTrue();
        assertThat(productAssetRepository.findByAsset_IdIn(List.of(firstAssetId, secondAssetId))).hasSize(2);
    }

    @Test
    void addProductAssets_rejectsDuplicateAssetIds() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");
        ProductModel product = saveProduct("Arabica Beans", true, categoryId, subCategoryId, null, 100);
        Long assetId = saveAsset("asset-" + UUID.randomUUID(), AssetType.IMAGE, false);

        mockMvc.perform(post(BASE_PATH + "/" + product.getId() + "/assets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("assetIds", List.of(assetId, assetId)))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation Error"))
                .andExpect(jsonPath("$.errors.errors.productAssetIdsUnique").value("Duplicate product assets not allowed!"));
    }

    @Test
    void addProductAssets_rejectsMissingProduct() throws Exception {
        Long assetId = saveAsset("asset-" + UUID.randomUUID(), AssetType.IMAGE, false);

        mockMvc.perform(post(BASE_PATH + "/999999/assets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("assetIds", List.of(assetId)))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors.detail").value("Product not found!"));
    }

    @Test
    void addProductAssets_rejectsMissingAsset() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");
        ProductModel product = saveProduct("Arabica Beans", true, categoryId, subCategoryId, null, 100);

        mockMvc.perform(post(BASE_PATH + "/" + product.getId() + "/assets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("assetIds", List.of(999999L)))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors.detail").value("One or more assets not found!"));
    }

    @Test
    void addProductAssets_rejectsAssetAlreadyAssigned() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");
        ProductModel product = saveProduct("Arabica Beans", true, categoryId, subCategoryId, null, 100);
        Long assetId = saveAsset("asset-" + UUID.randomUUID(), AssetType.IMAGE, true);

        mockMvc.perform(post(BASE_PATH + "/" + product.getId() + "/assets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("assetIds", List.of(assetId)))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors.detail")
                        .value("Assets with asset ids [" + assetId + "]are already assigned to other product assets!"));
    }

    @Test
    void deleteProductAsset_deletesAttachmentAndAsset() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");
        String fileId = "primary-" + UUID.randomUUID();
        Long assetId = saveAsset(fileId, AssetType.IMAGE, true);
        ProductModel product = saveProduct("Arabica Beans", true, categoryId, subCategoryId, assetId, 100);
        Long productAssetId = productAssetRepository.findAll().stream()
                .filter(productAsset -> productAsset.getProduct().getId().equals(product.getId()))
                .findFirst()
                .orElseThrow()
                .getId();

        mockMvc.perform(delete(BASE_PATH + "/" + product.getId() + "/assets/" + productAssetId))
                .andExpect(status().isNoContent());

        assertThat(productAssetRepository.findById(productAssetId)).isEmpty();
        assertThat(assetRepository.findById(assetId)).isEmpty();
        verify(imageKitHelper).deleteAssetQuietly(fileId);
    }

    @Test
    void deleteProductAsset_rejectsMissingProduct() throws Exception {
        mockMvc.perform(delete(BASE_PATH + "/999999/assets/1"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors.detail").value("Product not found!"));
    }

    @Test
    void deleteProductAsset_rejectsMissingProductAsset() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");
        ProductModel product = saveProduct("Arabica Beans", true, categoryId, subCategoryId, null, 100);

        mockMvc.perform(delete(BASE_PATH + "/" + product.getId() + "/assets/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors.detail").value("Product asset not found!"));
    }

    @Test
    void deleteProductAsset_rejectsAssetFromAnotherProduct() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");
        Long firstAssetId = saveAsset("first-" + UUID.randomUUID(), AssetType.IMAGE, true);
        ProductModel first = saveProduct("Arabica Beans", true, categoryId, subCategoryId, firstAssetId, 100);
        Long secondAssetId = saveAsset("second-" + UUID.randomUUID(), AssetType.IMAGE, true);
        ProductModel second = saveProduct("Robusta Beans", true, categoryId, subCategoryId, secondAssetId, 200);
        Long firstProductAssetId = productAssetRepository.findAll().stream()
                .filter(productAsset -> productAsset.getProduct().getId().equals(first.getId()))
                .findFirst()
                .orElseThrow()
                .getId();

        mockMvc.perform(delete(BASE_PATH + "/" + second.getId() + "/assets/" + firstProductAssetId))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.detail").value("This asset does not belongs to this product!"));
    }

    @Test
    void deleteProduct_deletesChildrenAndAssets() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");
        String fileId = "primary-" + UUID.randomUUID();
        Long assetId = saveAsset(fileId, AssetType.IMAGE, true);
        ProductModel product = saveProduct("Arabica Beans", true, categoryId, subCategoryId, assetId, 100, 200);
        Long variantId = product.getProductVariants().get(0).getId();
        Long colorId = product.getProductColors().get(0).getId();
        Long productAssetId = product.getProductAssets().get(0).getId();

        mockMvc.perform(delete(BASE_PATH + "/" + product.getId()))
                .andExpect(status().isNoContent());

        flushAndClear();

        assertThat(productRepository.findById(product.getId())).isEmpty();
        assertThat(productVariantRepository.findById(variantId)).isEmpty();
        assertThat(productColorRepository.findById(colorId)).isEmpty();
        assertThat(productAssetRepository.findById(productAssetId)).isEmpty();
        assertThat(assetRepository.findById(assetId)).isEmpty();
        verify(imageKitHelper).deleteAssetQuietly(fileId);
    }

    @Test
    void deleteProduct_rejectsMissingProduct() throws Exception {
        mockMvc.perform(delete(BASE_PATH + "/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors.detail").value("Product not found!"));
    }

    @Test
    void deleteProductVariant_deletesVariantAndRecalculatesMinimumPrice() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");
        ProductModel product = saveProduct("Arabica Beans", true, categoryId, subCategoryId, null, 100, 200);
        ProductVariantModel cheapest = product.getProductVariants().stream()
                .min((first, second) -> Integer.compare(first.getPrice(), second.getPrice()))
                .orElseThrow();

        mockMvc.perform(delete(BASE_PATH + "/" + product.getId() + "/variants/" + cheapest.getId()))
                .andExpect(status().isNoContent());

        flushAndClear();

        assertThat(productVariantRepository.findById(cheapest.getId())).isEmpty();
        assertThat(productRepository.findById(product.getId()).orElseThrow().getMinPrice()).isEqualTo(200);
    }

    @Test
    void deleteProductVariant_rejectsLastVariant() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");
        ProductModel product = saveProduct("Arabica Beans", true, categoryId, subCategoryId, null, 100);
        Long variantId = product.getProductVariants().get(0).getId();

        mockMvc.perform(delete(BASE_PATH + "/" + product.getId() + "/variants/" + variantId))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.detail").value("Cannot delete the last product variant!"));

        assertThat(productVariantRepository.findById(variantId)).isPresent();
    }

    @Test
    void deleteProductVariant_rejectsMissingProduct() throws Exception {
        mockMvc.perform(delete(BASE_PATH + "/999999/variants/1"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors.detail").value("Product not found!"));
    }

    @Test
    void deleteProductVariant_rejectsMissingVariant() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");
        ProductModel product = saveProduct("Arabica Beans", true, categoryId, subCategoryId, null, 100);

        mockMvc.perform(delete(BASE_PATH + "/" + product.getId() + "/variants/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors.detail").value("Product Variant not found!"));
    }

    @Test
    void deleteProductVariant_rejectsVariantFromAnotherProduct() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");
        ProductModel first = saveProduct("Arabica Beans", true, categoryId, subCategoryId, null, 100);
        ProductModel second = saveProduct("Robusta Beans", true, categoryId, subCategoryId, null, 200);
        Long firstVariantId = first.getProductVariants().get(0).getId();

        mockMvc.perform(delete(BASE_PATH + "/" + second.getId() + "/variants/" + firstVariantId))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.detail").value("This variant does not belongs to this product"));
    }

    @Test
    void deleteProductColor_deletesColor() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");
        ProductModel product = saveProduct("Arabica Beans", true, categoryId, subCategoryId, null, 100);
        Long colorId = product.getProductColors().get(0).getId();

        mockMvc.perform(delete(BASE_PATH + "/" + product.getId() + "/colors/" + colorId))
                .andExpect(status().isNoContent());

        flushAndClear();

        assertThat(productColorRepository.findById(colorId)).isEmpty();
        assertThat(productRepository.findById(product.getId())).isPresent();
        assertThat(productColorRepository.findByProduct_Id(product.getId())).hasSize(1);
    }

    @Test
    void deleteProductColor_rejectsLastColor() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");
        ProductModel product = saveProduct("Arabica Beans", true, categoryId, subCategoryId, null, 100);
        ProductColorModel color = product.getProductColors().get(0);
        product.getProductColors().remove(1);
        flushAndClear();

        mockMvc.perform(delete(BASE_PATH + "/" + product.getId() + "/colors/" + color.getId()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.detail").value("Cannot delete the last product color!"));

        assertThat(productColorRepository.findById(color.getId())).isPresent();
    }

    @Test
    void deleteProductColor_rejectsMissingProduct() throws Exception {
        mockMvc.perform(delete(BASE_PATH + "/999999/colors/1"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors.detail").value("Product not found!"));
    }

    @Test
    void deleteProductColor_rejectsMissingColor() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");
        ProductModel product = saveProduct("Arabica Beans", true, categoryId, subCategoryId, null, 100);

        mockMvc.perform(delete(BASE_PATH + "/" + product.getId() + "/colors/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors.detail").value("Product Color not found!"));
    }

    @Test
    void deleteProductColor_rejectsColorFromAnotherProduct() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");
        ProductModel first = saveProduct("Arabica Beans", true, categoryId, subCategoryId, null, 100);
        ProductModel second = saveProduct("Robusta Beans", true, categoryId, subCategoryId, null, 200);
        Long firstColorId = first.getProductColors().get(0).getId();

        mockMvc.perform(delete(BASE_PATH + "/" + second.getId() + "/colors/" + firstColorId))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.detail").value("This color does not belongs to this product"));
    }

    @Test
    void openApiDocs_describeAllProductOperations() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/admin/products'].post.operationId").value("createProduct"))
                .andExpect(jsonPath("$.paths['/api/v1/admin/products'].post.tags[0]").value("Admin - Products"))
                .andExpect(jsonPath("$.paths['/api/v1/admin/products'].get.operationId").value("listProducts"))
                .andExpect(jsonPath("$.paths['/api/v1/admin/products'].get.parameters[?(@.name=='sortBy')].schema.enum[0]").value("title"))
                .andExpect(jsonPath("$.paths['/api/v1/admin/products/{productId}'].get.operationId").value("getProductById"))
                .andExpect(jsonPath("$.paths['/api/v1/admin/products/{productId}'].patch.operationId").value("updateProduct"))
                .andExpect(jsonPath("$.paths['/api/v1/admin/products/{productId}/variants/{variantId}'].patch.operationId").value("updateProductVariant"))
                .andExpect(jsonPath("$.paths['/api/v1/admin/products/{productId}/colors/{colorId}'].patch.operationId").value("updateProductColor"))
                .andExpect(jsonPath("$.paths['/api/v1/admin/products/{productId}/assets'].post.operationId").value("addProductAssets"))
                .andExpect(jsonPath("$.paths['/api/v1/admin/products/{productId}/assets/{productAssetId}'].delete.operationId").value("deleteProductAsset"))
                .andExpect(jsonPath("$.paths['/api/v1/admin/products/{productId}/variants/{variantId}'].delete.operationId").value("deleteProductVariant"))
                .andExpect(jsonPath("$.paths['/api/v1/admin/products/{productId}/colors/{colorId}'].delete.operationId").value("deleteProductColor"))
                .andExpect(jsonPath("$.paths['/api/v1/admin/products/{productId}'].delete.operationId").value("deleteProduct"))
                .andExpect(jsonPath("$.paths['/api/v1/admin/products'].post.responses['400'].content['*/*'].schema['$ref']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/admin/products/{productId}/assets'].post.responses['400'].content['*/*'].schema['$ref']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/admin/products/{productId}/assets/{productAssetId}'].delete.responses['204']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/admin/products/{productId}/variants/{variantId}'].delete.responses['204']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/admin/products/{productId}/colors/{colorId}'].delete.responses['204']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/admin/products/{productId}'].delete.responses['204']").exists());
    }

    private int createCategory(String name) {
        CategoryModel category = new CategoryModel();
        category.setName(name);
        return this.categoryRepository.save(category).getId();
    }

    private int createSubCategory(int categoryId, String name) {
        CategoryModel category = this.categoryRepository.findById(categoryId).orElseThrow();
        SubCategoryModel subCategory = new SubCategoryModel();
        subCategory.setName(name);
        subCategory.setCategory(category);
        return this.subCategoryRepository.save(subCategory).getId();
    }

    private Long saveAsset(String fileId, AssetType assetType, boolean assigned) {
        AssetModel asset = new AssetModel();
        asset.setUrl("https://cdn.test/" + fileId);
        asset.setFileId(fileId);
        asset.setAssetType(assetType);
        asset.setIsAssigned(assigned);
        return this.assetRepository.save(asset).getId();
    }

    private ProductModel saveProduct(String title, boolean published, int categoryId, int subCategoryId,
                                     Long primaryAssetId, int... prices) {
        ProductModel product = new ProductModel();
        product.setTitle(title);
        product.setSlug(UUID.randomUUID().toString().replace("-", "").substring(0, 12));
        product.setIsPublished(published);
        product.setDetails("Details for " + title);
        product.setMinPrice(prices[0]);
        product.setCategory(this.categoryRepository.findById(categoryId).orElseThrow());
        product.setSubCategory(this.subCategoryRepository.findById(subCategoryId).orElseThrow());

        for (int price : prices) {
            product.addVariant(new ProductVariantModel(ProductSizeUnit.CM, 100, price + 1000, price, (float) price, 5));
        }

        product.addColor(new ProductColorModel("#111111", "Black"));
        product.addColor(new ProductColorModel("#FFFFFF", "White"));

        if (primaryAssetId != null) {
            ProductAssetModel productAsset = new ProductAssetModel();
            productAsset.setIsPrimary(true);
            productAsset.setAsset(this.assetRepository.getReferenceById(primaryAssetId));
            product.addProductAsset(productAsset);
        }

        return this.productRepository.save(product);
    }

    private long createProduct(int categoryId, int subCategoryId, Long assetId, String title) throws Exception {
        String response = mockMvc.perform(post(BASE_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(productRequest(categoryId, subCategoryId, List.of(assetId), assetId, title))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return jsonLong(response, "$.data.id");
    }

    private Map<String, Object> productRequest(int categoryId, int subCategoryId, List<Long> assetIds,
                                               Long primaryAssetId, String title) {
        return new java.util.LinkedHashMap<>(Map.of(
                "title", title,
                "details", "Details for " + title,
                "categoryId", categoryId,
                "subCategoryId", subCategoryId,
                "variants", List.of(variant(100, 200, 10F, ProductSizeUnit.CM)),
                "colors", List.of(Map.of("color", "#6F4E37", "label", "Coffee Brown")),
                "assetIds", assetIds,
                "primaryAssetId", primaryAssetId
        ));
    }

    private Map<String, Object> variant(int price, int comparePrice, float size, ProductSizeUnit unit) {
        return Map.of(
                "stock", 10,
                "size", size,
                "price", price,
                "comparePrice", comparePrice,
                "weight", 100,
                "unit", unit.name()
        );
    }

    private void flushAndClear() {
        this.entityManager.flush();
        this.entityManager.clear();
    }

    private String json(Object value) throws Exception {
        return this.objectMapper.writeValueAsString(value);
    }

    private long jsonLong(String response, String path) {
        return ((Number) JsonPath.read(response, path)).longValue();
    }
}
