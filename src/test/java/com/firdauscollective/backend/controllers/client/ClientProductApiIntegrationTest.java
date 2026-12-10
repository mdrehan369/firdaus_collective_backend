package com.firdauscollective.backend.controllers.client;

import com.firdauscollective.backend.models.AssetModel;
import com.firdauscollective.backend.models.CategoryModel;
import com.firdauscollective.backend.models.ProductAssetModel;
import com.firdauscollective.backend.models.ProductColorModel;
import com.firdauscollective.backend.models.ProductModel;
import com.firdauscollective.backend.models.ProductVariantModel;
import com.firdauscollective.backend.models.SubCategoryModel;
import com.firdauscollective.backend.repositories.AssetRepository;
import com.firdauscollective.backend.repositories.CategoryRepository;
import com.firdauscollective.backend.repositories.ProductRepository;
import com.firdauscollective.backend.repositories.SubCategoryRepository;
import com.firdauscollective.backend.utils.enums.AssetType;
import com.firdauscollective.backend.utils.enums.ProductSizeUnit;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.jpa.properties.hibernate.generate_statistics=true",
        "logging.level.org.hibernate.engine.internal.StatisticalLoggingSessionEventListener=WARN"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ClientProductApiIntegrationTest {

    private static final String BASE_PATH = "/api/v1/products";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private SubCategoryRepository subCategoryRepository;

    @Autowired
    private AssetRepository assetRepository;

    @Autowired
    private ProductRepository productRepository;

    @Test
    void getClientProducts_returnsPublishedProductDetails() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");
        String imageFileId = "image-" + UUID.randomUUID();
        Long imageAssetId = saveAsset(imageFileId, AssetType.IMAGE);
        ProductModel product = saveProduct("Alpha Beans", true, categoryId, subCategoryId, imageAssetId, 100, 200);

        saveProduct("Hidden Beans", false, categoryId, subCategoryId, null, 300);
        flushAndClear();

        mockMvc.perform(get(BASE_PATH)
                        .param("search", "Alpha")
                        .param("sortBy", "title")
                        .param("sortOrder", "ASC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.items[0].id").value(product.getId()))
                .andExpect(jsonPath("$.data.items[0].title").value("Alpha Beans"))
                .andExpect(jsonPath("$.data.items[0].category.id").value(categoryId))
                .andExpect(jsonPath("$.data.items[0].subCategory.id").value(subCategoryId))
                .andExpect(jsonPath("$.data.items[0].productVariants.length()").value(2))
                .andExpect(jsonPath("$.data.items[0].productColors.length()").value(2))
                .andExpect(jsonPath("$.data.items[0].imageUrl").value("https://cdn.test/" + imageFileId))
                .andExpect(jsonPath("$.data.totalItems").value(1));
    }

    @Test
    void getClientProducts_usesBoundedNumberOfQueries() throws Exception {
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");

        for (int i = 0; i < 3; i++) {
            Long assetId = saveAsset("image-" + UUID.randomUUID(), AssetType.IMAGE);
            saveProduct("Product " + i, true, categoryId, subCategoryId, assetId, 100 + i);
        }
        flushAndClear();

        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();

        mockMvc.perform(get(BASE_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(3));

        assertThat(statistics.getPrepareStatementCount()).isLessThanOrEqualTo(5);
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

    private Long saveAsset(String fileId, AssetType assetType) {
        AssetModel asset = new AssetModel();
        asset.setUrl("https://cdn.test/" + fileId);
        asset.setFileId(fileId);
        asset.setAssetType(assetType);
        asset.setIsAssigned(false);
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

    private void flushAndClear() {
        this.entityManager.flush();
        this.entityManager.clear();
    }
}
