package com.firdauscollective.backend.dtos.product;

import com.firdauscollective.backend.utils.enums.ProductSizeUnit;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class ProductRequestValidationTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void createProductRejectsDuplicateVariants() {
        CreateProductVariantRequest variant = variant(10F, ProductSizeUnit.CM);
        CreateProductRequest request = request(
                List.of(variant, variant),
                List.of(color()),
                List.of(10L),
                10L
        );

        assertThat(messages(validator.validate(request)))
                .contains("Duplicate variants with the same size and unit are not allowed!");
    }

    @Test
    void createProductRejectsDuplicateColorsAndLabels() {
        CreateProductRequest request = request(
                List.of(variant(10F, ProductSizeUnit.CM)),
                List.of(color(), color()),
                List.of(10L),
                10L
        );

        assertThat(messages(validator.validate(request)))
                .contains("Duplicate colors or labels are not allowed!");
    }

    @Test
    void createProductRejectsDuplicateAssetIds() {
        CreateProductRequest request = request(
                List.of(variant(10F, ProductSizeUnit.CM)),
                List.of(color()),
                List.of(10L, 10L),
                10L
        );

        assertThat(messages(validator.validate(request)))
                .contains("Duplicate product assets not allowed!");
    }

    @Test
    void createProductRejectsPrimaryAssetOutsideAssetIds() {
        CreateProductRequest request = request(
                List.of(variant(10F, ProductSizeUnit.CM)),
                List.of(color()),
                List.of(10L),
                11L
        );

        assertThat(messages(validator.validate(request)))
                .contains("Primary asset not found in the list!");
    }

    @Test
    void createProductHandlesNullAssetIdsWithoutThrowing() {
        CreateProductRequest request = new CreateProductRequest(
                "Arabica Beans",
                "Details",
                1,
                2,
                List.of(variant(10F, ProductSizeUnit.CM)),
                List.of(color()),
                null,
                null
        );

        Set<ConstraintViolation<CreateProductRequest>> violations = validator.validate(request);

        assertThat(violations).isNotEmpty();
        assertThat(paths(violations)).contains("assetIds", "primaryAssetId");
    }

    @Test
    void createVariantRejectsComparePriceBelowPrice() {
        CreateProductVariantRequest request = new CreateProductVariantRequest(10, 10F, 100, 90, 100, ProductSizeUnit.CM);

        assertThat(messages(validator.validate(request)))
                .contains("Compare price should be greater than price");
    }

    @Test
    void updateVariantRejectsComparePriceBelowPrice() {
        UpdateProductVariantRequest request = new UpdateProductVariantRequest(null, null, 100, 90, null, null);

        assertThat(messages(validator.validate(request)))
                .contains("Compare price should be greater than price");
    }

    @Test
    void updateProductRejectsTooLongDetails() {
        UpdateProductRequest request = new UpdateProductRequest(null, null, "a".repeat(2001), null, null);

        assertThat(messages(validator.validate(request)))
                .contains("Details cannot exceed 2000 characters");
    }

    @Test
    void updateColorRejectsTooLongColorAndLabel() {
        UpdateProductColorRequest request = new UpdateProductColorRequest("a".repeat(101), "b".repeat(17));

        Set<ConstraintViolation<UpdateProductColorRequest>> violations = validator.validate(request);

        assertThat(paths(violations)).contains("label", "color");
    }

    @Test
    void addProductAssetsRejectsEmptyAssetIds() {
        AddProductAssetRequest request = new AddProductAssetRequest(List.of());

        assertThat(messages(validator.validate(request)))
                .contains("Asset identifiers are required");
    }

    @Test
    void addProductAssetsRejectsDuplicateAssetIds() {
        AddProductAssetRequest request = new AddProductAssetRequest(List.of(10L, 10L));

        assertThat(messages(validator.validate(request)))
                .contains("Duplicate product assets not allowed!");
    }

    @Test
    void addProductAssetsAcceptsUniqueAssetIds() {
        AddProductAssetRequest request = new AddProductAssetRequest(List.of(10L, 11L));

        assertThat(validator.validate(request)).isEmpty();
    }

    private CreateProductRequest request(List<CreateProductVariantRequest> variants,
                                         List<CreateProductColorRequest> colors,
                                         List<Long> assetIds,
                                         Long primaryAssetId) {
        return new CreateProductRequest(
                "Arabica Beans",
                "Details",
                1,
                2,
                variants,
                colors,
                assetIds,
                primaryAssetId
        );
    }

    private CreateProductVariantRequest variant(float size, ProductSizeUnit unit) {
        return new CreateProductVariantRequest(10, size, 100, 200, 100, unit);
    }

    private CreateProductColorRequest color() {
        return new CreateProductColorRequest("#6F4E37", "Coffee Brown");
    }

    private List<String> messages(Set<? extends ConstraintViolation<?>> violations) {
        return violations.stream().map(ConstraintViolation::getMessage).toList();
    }

    private List<String> paths(Set<? extends ConstraintViolation<?>> violations) {
        return violations.stream().map(violation -> violation.getPropertyPath().toString()).toList();
    }
}
