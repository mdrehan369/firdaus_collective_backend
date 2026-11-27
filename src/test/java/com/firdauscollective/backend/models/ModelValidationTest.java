package com.firdauscollective.backend.models;

import com.firdauscollective.backend.utils.enums.AssetType;
import com.firdauscollective.backend.utils.enums.ProductSizeUnit;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class ModelValidationTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void categoryRequiresAValidName() {
        CategoryModel category = new CategoryModel();
        assertThat(validator.validate(category)).isNotEmpty();

        category.setName("a");
        assertThat(validator.validate(category)).extracting(ConstraintViolation::getMessage)
                .contains("Name must be between 2 and 100 characters");

        category.setName("beverages");
        assertThat(validator.validate(category)).isEmpty();
    }

    @Test
    void subCategoryRequiresAValidNameAndCategory() {
        SubCategoryModel subCategory = new SubCategoryModel();
        assertThat(validator.validate(subCategory)).extracting(ConstraintViolation::getMessage)
                .contains("Subcategory name is required", "Category is required");

        CategoryModel category = new CategoryModel();
        category.setName("beverages");
        subCategory.setName("coffee");
        subCategory.setCategory(category);

        assertThat(validator.validate(subCategory)).isEmpty();
    }

    @Test
    void productRequiresCoreFields() {
        ProductModel product = new ProductModel();
        product.setIsPublished(null);

        assertThat(validator.validate(product)).extracting(ConstraintViolation::getMessage)
                .contains(
                        "Product title is required",
                        "Product slug is required",
                        "Product details are required",
                        "Minimum price is required",
                        "Category is required",
                        "Subcategory is required",
                        "Published flag is required"
                );
    }

    @Test
    void productRejectsInvalidSlugAndNonPositiveMinPrice() {
        ProductModel product = validProduct();
        product.setSlug("Invalid Slug");
        product.setMinPrice(0);

        assertThat(validator.validate(product)).extracting(ConstraintViolation::getMessage)
                .contains(
                        "Slug must contain only lowercase letters, numbers and hyphens",
                        "Minimum price must be greater than zero"
                );
    }

    @Test
    void validProductPassesValidation() {
        assertThat(validator.validate(validProduct())).isEmpty();
    }

    @Test
    void variantRejectsInvalidStockPriceAndPriceRange() {
        ProductVariantModel variant = new ProductVariantModel();
        variant.setProduct(validProduct());
        variant.setStock(-1);
        variant.setPrice(0);
        variant.setComparePrice(-1);

        assertThat(validator.validate(variant)).extracting(ConstraintViolation::getMessage)
                .contains(
                        "Stock cannot be negative",
                        "Price must be greater than zero",
                        "Compare price must be greater than or equal to price"
                );
    }

    @Test
    void variantRequiresSizeAndUnitTogether() {
        ProductVariantModel variant = new ProductVariantModel();
        variant.setProduct(validProduct());
        variant.setStock(5);
        variant.setPrice(100);
        variant.setSize(10f);

        assertThat(validator.validate(variant)).extracting(ConstraintViolation::getMessage)
                .contains("Size and unit must be provided together");
    }

    @Test
    void validVariantPassesValidation() {
        ProductVariantModel variant = new ProductVariantModel();
        variant.setProduct(validProduct());
        variant.setStock(5);
        variant.setPrice(100);
        variant.setComparePrice(120);
        variant.setSize(10f);
        variant.setUnit(ProductSizeUnit.CM);
        variant.setWeight(500);

        assertThat(validator.validate(variant)).isEmpty();
    }

    @Test
    void assetRequiresUrlFileIdAndType() {
        AssetModel asset = new AssetModel();
        asset.setUrl(" ");
        asset.setFileId(null);
        asset.setAssetType(null);

        assertThat(validator.validate(asset)).extracting(ConstraintViolation::getMessage)
                .contains("Asset URL is required", "File ID is required", "Asset type is required");
    }

    @Test
    void validAssetPassesValidation() {
        AssetModel asset = new AssetModel();
        asset.setUrl("https://example.com/image.jpg");
        asset.setFileId("file-1");
        asset.setAssetType(AssetType.IMAGE);

        assertThat(validator.validate(asset)).isEmpty();
    }

    @Test
    void productColorRequiresColorAndLabel() {
        ProductColorModel color = new ProductColorModel();
        color.setProduct(validProduct());
        color.setColor(" ");
        color.setLabel(null);

        assertThat(validator.validate(color)).extracting(ConstraintViolation::getMessage)
                .contains("Color is required", "Color label is required");
    }

    @Test
    void validProductColorPassesValidation() {
        ProductColorModel color = new ProductColorModel();
        color.setProduct(validProduct());
        color.setColor("#ffffff");
        color.setLabel("White");

        assertThat(validator.validate(color)).isEmpty();
    }

    @Test
    void productAssetRequiresProductAssetAndPrimaryFlag() {
        ProductAssetModel productAsset = new ProductAssetModel();
        productAsset.setIsPrimary(null);

        assertThat(validator.validate(productAsset)).extracting(ConstraintViolation::getMessage)
                .contains("isPrimary is required!", "Product is required", "Asset is required");
    }

    @Test
    void validProductAssetPassesValidation() {
        ProductAssetModel productAsset = new ProductAssetModel();
        productAsset.setProduct(validProduct());
        productAsset.setAsset(validAsset());
        productAsset.setIsPrimary(true);

        assertThat(validator.validate(productAsset)).isEmpty();
    }

    private AssetModel validAsset() {
        AssetModel asset = new AssetModel();
        asset.setUrl("https://example.com/image.jpg");
        asset.setFileId("file-1");
        asset.setAssetType(AssetType.IMAGE);
        return asset;
    }

    private ProductModel validProduct() {
        CategoryModel category = new CategoryModel();
        category.setName("beverages");

        SubCategoryModel subCategory = new SubCategoryModel();
        subCategory.setName("coffee");
        subCategory.setCategory(category);

        ProductModel product = new ProductModel();
        product.setTitle("Test Product");
        product.setSlug("test-product");
        product.setDetails("Product details");
        product.setMinPrice(100);
        product.setIsPublished(true);
        product.setCategory(category);
        product.setSubCategory(subCategory);

        return product;
    }
}
