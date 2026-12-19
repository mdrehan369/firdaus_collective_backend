package com.firdauscollective.backend.repositories;

import com.firdauscollective.backend.models.CategoryModel;
import com.firdauscollective.backend.models.ProductModel;
import com.firdauscollective.backend.models.ProductVariantModel;
import com.firdauscollective.backend.models.SubCategoryModel;
import com.firdauscollective.backend.utils.enums.ProductSizeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class ProductVariantRepositoryTest {

    @Autowired
    private ProductVariantRepository productVariantRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private SubCategoryRepository subCategoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void reserveStock_incrementsReservedWithoutChangingStock() {
        ProductVariantModel variant = saveVariant(10, 0);

        int updated = productVariantRepository.reserveStock(variant.getId(), 3);

        assertThat(updated).isEqualTo(1);
        assertStock(variant.getId(), 10, 3);
    }

    @Test
    void reserveStock_rejectsRequestAboveAvailableStock() {
        ProductVariantModel variant = saveVariant(5, 3);

        int updated = productVariantRepository.reserveStock(variant.getId(), 3);

        assertThat(updated).isZero();
        assertStock(variant.getId(), 5, 3);
    }

    @Test
    void commitStock_decrementsStockAndReserved() {
        ProductVariantModel variant = saveVariant(10, 5);

        int updated = productVariantRepository.commitStock(variant.getId(), 2);

        assertThat(updated).isEqualTo(1);
        assertStock(variant.getId(), 8, 3);
    }

    @Test
    void releaseStock_decrementsReservedWithoutChangingStock() {
        ProductVariantModel variant = saveVariant(10, 5);

        int updated = productVariantRepository.releaseStock(variant.getId(), 2);

        assertThat(updated).isEqualTo(1);
        assertStock(variant.getId(), 10, 3);
    }

    private void assertStock(Long variantId, int expectedStock, int expectedReserved) {
        entityManager.flush();
        entityManager.clear();

        ProductVariantModel refreshed = entityManager.find(ProductVariantModel.class, variantId);
        assertThat(refreshed.getStock()).isEqualTo(expectedStock);
        assertThat(refreshed.getReservedStock()).isEqualTo(expectedReserved);
    }

    private ProductVariantModel saveVariant(int stock, int reservedStock) {
        CategoryModel category = new CategoryModel();
        category.setName("category");
        categoryRepository.save(category);

        SubCategoryModel subCategory = new SubCategoryModel();
        subCategory.setName("subcategory");
        subCategory.setCategory(category);
        subCategoryRepository.save(subCategory);

        ProductModel product = new ProductModel();
        product.setTitle("Test product");
        product.setSlug("test-product");
        product.setDetails("Test details");
        product.setMinPrice(100);
        product.setCategory(category);
        product.setSubCategory(subCategory);

        ProductVariantModel variant = new ProductVariantModel(ProductSizeUnit.CM, 100, 150, 100, 10f, stock);
        variant.setReservedStock(reservedStock);
        product.addVariant(variant);

        productRepository.save(product);
        entityManager.flush();

        return variant;
    }
}
