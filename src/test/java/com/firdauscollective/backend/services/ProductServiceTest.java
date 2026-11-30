package com.firdauscollective.backend.services;

import com.firdauscollective.backend.core.exceptions.BadRequestException;
import com.firdauscollective.backend.core.exceptions.ResourceAlreadyExistsException;
import com.firdauscollective.backend.core.exceptions.ResourceNotFoundException;
import com.firdauscollective.backend.dtos.common.PagedResponse;
import com.firdauscollective.backend.dtos.common.PaginationRequest;
import com.firdauscollective.backend.dtos.product.CreateProductColorRequest;
import com.firdauscollective.backend.dtos.product.CreateProductRequest;
import com.firdauscollective.backend.dtos.product.AddProductAssetRequest;
import com.firdauscollective.backend.dtos.product.CreateProductVariantRequest;
import com.firdauscollective.backend.dtos.product.ProductAssetResponse;
import com.firdauscollective.backend.dtos.product.ProductColorResponse;
import com.firdauscollective.backend.dtos.product.ProductResponse;
import com.firdauscollective.backend.dtos.product.ProductSummary;
import com.firdauscollective.backend.dtos.product.ProductVariantResponse;
import com.firdauscollective.backend.dtos.product.UpdateProductColorRequest;
import com.firdauscollective.backend.dtos.product.UpdateProductRequest;
import com.firdauscollective.backend.dtos.product.UpdateProductVariantRequest;
import com.firdauscollective.backend.mappers.ProductAssetMapper;
import com.firdauscollective.backend.mappers.ProductColorMapper;
import com.firdauscollective.backend.mappers.ProductMapper;
import com.firdauscollective.backend.mappers.ProductVariantMapper;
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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private AssetService assetService;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private AssetRepository assetRepository;

    @Mock
    private ProductAssetRepository productAssetRepository;

    @Mock
    private SubCategoryRepository subCategoryRepository;

    @Mock
    private ProductVariantRepository productVariantRepository;

    @Mock
    private ProductColorRepository productColorRepository;

    @Mock
    private ProductMapper productMapper;

    @Mock
    private ProductVariantMapper productVariantMapper;

    @Mock
    private ProductColorMapper productColorMapper;

    @Mock
    private ProductAssetMapper productAssetMapper;

    @InjectMocks
    private ProductService productService;

    @Test
    void createProduct_buildsProductWithMinimumPriceAndPrimaryAsset() {
        CategoryModel category = category(1);
        SubCategoryModel subCategory = subCategory(2, category);
        AssetModel asset = asset(10L);
        CreateProductRequest request = new CreateProductRequest(
                "Arabica Beans",
                "Details",
                1,
                2,
                List.of(
                        new CreateProductVariantRequest(10, 10F, 100, 200, 100, ProductSizeUnit.CM),
                        new CreateProductVariantRequest(5, 20F, 90, 150, 200, ProductSizeUnit.CM)
                ),
                List.of(new CreateProductColorRequest("#6F4E37", "Coffee Brown")),
                List.of(10L),
                10L
        );

        when(categoryRepository.existsById(1)).thenReturn(true);
        when(subCategoryRepository.findById(2)).thenReturn(Optional.of(subCategory));
        when(assetRepository.countByIdIn(List.of(10L))).thenReturn(1L);
        when(productRepository.existsByTitle("Arabica Beans")).thenReturn(false);
        when(assetRepository.findByIdInAndIsAssignedTrue(List.of(10L))).thenReturn(List.of());
        when(assetRepository.getReferenceById(10L)).thenReturn(asset);
        when(productRepository.save(any(ProductModel.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(productMapper.toResponse(any(ProductModel.class))).thenReturn(productResponse(1L, "Arabica Beans"));

        ProductResponse response = productService.createProduct(request);

        assertThat(response.title()).isEqualTo("Arabica Beans");
        ArgumentCaptor<ProductModel> captor = ArgumentCaptor.forClass(ProductModel.class);
        verify(productRepository).save(captor.capture());
        ProductModel saved = captor.getValue();
        assertThat(saved.getSlug()).hasSize(20);
        assertThat(saved.getMinPrice()).isEqualTo(90);
        assertThat(saved.getProductVariants()).hasSize(2);
        assertThat(saved.getProductColors()).hasSize(1);
        assertThat(saved.getProductAssets()).hasSize(1);
        assertThat(saved.getProductAssets().get(0).getIsPrimary()).isTrue();
        assertThat(saved.getProductAssets().get(0).getAsset().getIsAssigned()).isTrue();
    }

    @Test
    void createProduct_rejectsMissingCategory() {
        CreateProductRequest request = new CreateProductRequest(
                "Arabica Beans", "Details", 1, 2,
                List.of(new CreateProductVariantRequest(10, 10F, 100, 200, 100, ProductSizeUnit.CM)),
                List.of(new CreateProductColorRequest("#6F4E37", "Coffee Brown")),
                List.of(10L), 10L
        );
        when(categoryRepository.existsById(1)).thenReturn(false);

        assertThatThrownBy(() -> productService.createProduct(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("No category found");

        verify(productRepository, never()).save(any());
    }

    @Test
    void createProduct_rejectsSubCategoryFromOtherCategory() {
        CategoryModel category = category(1);
        SubCategoryModel subCategory = subCategory(2, category);
        CreateProductRequest request = new CreateProductRequest(
                "Arabica Beans", "Details", 99, 2,
                List.of(new CreateProductVariantRequest(10, 10F, 100, 200, 100, ProductSizeUnit.CM)),
                List.of(new CreateProductColorRequest("#6F4E37", "Coffee Brown")),
                List.of(10L), 10L
        );

        when(categoryRepository.existsById(99)).thenReturn(true);
        when(subCategoryRepository.findById(2)).thenReturn(Optional.of(subCategory));

        assertThatThrownBy(() -> productService.createProduct(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("This subcategory does not belong to this category");
    }

    @Test
    void createProduct_rejectsDuplicateTitle() {
        CategoryModel category = category(1);
        SubCategoryModel subCategory = subCategory(2, category);
        CreateProductRequest request = new CreateProductRequest(
                "Arabica Beans", "Details", 1, 2,
                List.of(new CreateProductVariantRequest(10, 10F, 100, 200, 100, ProductSizeUnit.CM)),
                List.of(new CreateProductColorRequest("#6F4E37", "Coffee Brown")),
                List.of(10L), 10L
        );

        when(categoryRepository.existsById(1)).thenReturn(true);
        when(subCategoryRepository.findById(2)).thenReturn(Optional.of(subCategory));
        when(assetRepository.countByIdIn(List.of(10L))).thenReturn(1L);
        when(productRepository.existsByTitle("Arabica Beans")).thenReturn(true);

        assertThatThrownBy(() -> productService.createProduct(request))
                .isInstanceOf(ResourceAlreadyExistsException.class)
                .hasMessage("Product with this title already exists!");
    }

    @Test
    void createProduct_rejectsAlreadyAssignedAssets() {
        CategoryModel category = category(1);
        SubCategoryModel subCategory = subCategory(2, category);
        CreateProductRequest request = new CreateProductRequest(
                "Arabica Beans", "Details", 1, 2,
                List.of(new CreateProductVariantRequest(10, 10F, 100, 200, 100, ProductSizeUnit.CM)),
                List.of(new CreateProductColorRequest("#6F4E37", "Coffee Brown")),
                List.of(10L), 10L
        );

        when(categoryRepository.existsById(1)).thenReturn(true);
        when(subCategoryRepository.findById(2)).thenReturn(Optional.of(subCategory));
        when(assetRepository.countByIdIn(List.of(10L))).thenReturn(1L);
        when(productRepository.existsByTitle("Arabica Beans")).thenReturn(false);
        when(assetRepository.findByIdInAndIsAssignedTrue(List.of(10L))).thenReturn(List.of(asset(10L)));

        assertThatThrownBy(() -> productService.createProduct(request))
                .isInstanceOf(ResourceAlreadyExistsException.class)
                .hasMessageContaining("already assigned to other product assets");
    }

    @Test
    void getProducts_usesAllowedSortFieldAndBuildsPagedResponse() {
        PaginationRequest pagination = new PaginationRequest(2, 5, "coffee", "minPrice", null);
        when(productRepository.findProductListing(any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(productListing())));

        PagedResponse<?> response = productService.getProducts(pagination);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(productRepository).findProductListing(org.mockito.ArgumentMatchers.eq("coffee"), captor.capture());
        Pageable pageable = captor.getValue();
        assertThat(pageable.getPageNumber()).isEqualTo(1);
        assertThat(pageable.getPageSize()).isEqualTo(5);
        assertThat(pageable.getSort().getOrderFor("minPrice")).isNotNull();
        assertThat(response.page()).isEqualTo(2);
        assertThat(response.limit()).isEqualTo(5);
        assertThat(response.totalItems()).isEqualTo(1);
        assertThat(response.items()).hasSize(1);
    }

    @Test
    void getProductById_returnsMappedProduct() {
        ProductModel product = product(1L);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productMapper.toResponse(product)).thenReturn(productResponse(1L, product.getTitle()));

        ProductResponse response = productService.getProductById(1L);

        assertThat(response.title()).isEqualTo(product.getTitle());
    }

    @Test
    void getProductById_rejectsUnknownProduct() {
        when(productRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.getProductById(1L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Product not found!");
    }

    @Test
    void updateProduct_appliesPartialUpdates() {
        ProductModel product = product(1L);
        CategoryModel newCategory = category(3);
        SubCategoryModel newSubCategory = subCategory(4, newCategory);
        UpdateProductRequest request = new UpdateProductRequest(
                "Updated Title", false, "Updated details", 3, 4
        );

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(categoryRepository.findById(3)).thenReturn(Optional.of(newCategory));
        when(subCategoryRepository.findById(4)).thenReturn(Optional.of(newSubCategory));
        when(productRepository.existsByTitle("Updated Title")).thenReturn(false);
        when(productRepository.save(product)).thenReturn(product);
        when(productMapper.toProductSummary(product)).thenReturn(summary(product));

        productService.updateProduct(1L, request);

        assertThat(product.getTitle()).isEqualTo("Updated Title");
        assertThat(product.getIsPublished()).isFalse();
        assertThat(product.getDetails()).isEqualTo("Updated details");
        assertThat(product.getSubCategory()).isSameAs(newSubCategory);
    }

    @Test
    void updateProduct_rejectsMismatchedCategoryAndSubCategory() {
        ProductModel product = product(1L);
        CategoryModel otherCategory = category(3);
        SubCategoryModel otherSubCategory = subCategory(4, otherCategory);
        UpdateProductRequest request = new UpdateProductRequest(null, null, null, null, 4);

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(subCategoryRepository.findById(4)).thenReturn(Optional.of(otherSubCategory));

        assertThatThrownBy(() -> productService.updateProduct(1L, request))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("This subcategory does not belongs to this category");
    }

    @Test
    void updateProduct_rejectsDuplicateTitle() {
        ProductModel product = product(1L);
        UpdateProductRequest request = new UpdateProductRequest("Other Title", null, null, null, null);

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productRepository.existsByTitle("Other Title")).thenReturn(true);

        assertThatThrownBy(() -> productService.updateProduct(1L, request))
                .isInstanceOf(ResourceAlreadyExistsException.class)
                .hasMessage("Product already exists with this title!");
    }

    @Test
    void updateProductVariant_recalculatesParentMinimumPriceAfterPriceChange() {
        ProductModel product = product(1L);
        ProductVariantModel first = variant(10L, product, 100, 10F);
        ProductVariantModel second = variant(11L, product, 200, 20F);
        product.getProductVariants().add(first);
        product.getProductVariants().add(second);

        UpdateProductVariantRequest request = new UpdateProductVariantRequest(5, null, 50, null, null, null);

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productVariantRepository.findById(10L)).thenReturn(Optional.of(first));
        when(productVariantRepository.existsByProductIdAndUnitAndSizeAndIdNot(1L, first.getUnit(), first.getSize(), 10L)).thenReturn(false);
        when(productRepository.save(product)).thenReturn(product);
        when(productVariantRepository.save(first)).thenReturn(first);
        when(productVariantMapper.toResponse(first)).thenReturn(variantResponse(first));

        productService.updateProductVariant(1L, 10L, request);

        assertThat(first.getPrice()).isEqualTo(50);
        assertThat(product.getMinPrice()).isEqualTo(50);
    }

    @Test
    void updateProductVariant_rejectsVariantFromOtherProduct() {
        ProductModel product = product(1L);
        ProductModel otherProduct = product(2L);
        ProductVariantModel variant = variant(10L, otherProduct, 100, 10F);

        UpdateProductVariantRequest request = new UpdateProductVariantRequest(null, null, null, null, null, null);

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productVariantRepository.findById(10L)).thenReturn(Optional.of(variant));

        assertThatThrownBy(() -> productService.updateProductVariant(1L, 10L, request))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("This variant does not belongs to this product");
    }

    @Test
    void updateProductVariant_rejectsComparePriceBelowPrice() {
        ProductModel product = product(1L);
        ProductVariantModel variant = variant(10L, product, 100, 10F);
        UpdateProductVariantRequest request = new UpdateProductVariantRequest(null, null, 100, 90, null, null);

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productVariantRepository.findById(10L)).thenReturn(Optional.of(variant));

        assertThatThrownBy(() -> productService.updateProductVariant(1L, 10L, request))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Compare price cannot be less than price");
    }

    @Test
    void updateProductVariant_rejectsDuplicateSizeAndUnit() {
        ProductModel product = product(1L);
        ProductVariantModel variant = variant(10L, product, 100, 10F);
        UpdateProductVariantRequest request = new UpdateProductVariantRequest(null, 10F, null, null, null, null);

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productVariantRepository.findById(10L)).thenReturn(Optional.of(variant));
        when(productVariantRepository.existsByProductIdAndUnitAndSizeAndIdNot(1L, ProductSizeUnit.CM, 10F, 10L)).thenReturn(true);

        assertThatThrownBy(() -> productService.updateProductVariant(1L, 10L, request))
                .isInstanceOf(ResourceAlreadyExistsException.class)
                .hasMessage("Variant with this size and unit already exists!");
    }

    @Test
    void updateProductColor_usesValueEqualityForDuplicateDetection() {
        ProductModel product = product(1L);
        ProductColorModel color = color(10L, "#111111", "Black", product);
        ProductColorModel other = color(11L, "#FFFFFF", "White", product);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productColorRepository.findById(10L)).thenReturn(Optional.of(color));
        when(productColorRepository.findByProduct_Id(1L)).thenReturn(List.of(color, other));
        UpdateProductColorRequest request = new UpdateProductColorRequest(null, new String("#FFFFFF"));

        assertThatThrownBy(() -> productService.updateProductColor(1L, 10L, request))
                .isInstanceOf(ResourceAlreadyExistsException.class)
                .hasMessage("Product color with this color already exists!");
    }

    @Test
    void updateProductColor_updatesLabelWhenNoDuplicateExists() {
        ProductModel product = product(1L);
        ProductColorModel color = color(10L, "#111111", "Black", product);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productColorRepository.findById(10L)).thenReturn(Optional.of(color));
        when(productColorRepository.findByProduct_Id(1L)).thenReturn(List.of(color));
        when(productColorRepository.save(color)).thenReturn(color);
        when(productColorMapper.toResponse(color)).thenReturn(colorResponse(color));
        UpdateProductColorRequest request = new UpdateProductColorRequest("Dark", null);

        productService.updateProductColor(1L, 10L, request);

        assertThat(color.getLabel()).isEqualTo("Dark");
    }

    @Test
    void updateProductColor_rejectsColorFromOtherProduct() {
        ProductModel product = product(1L);
        ProductModel otherProduct = product(2L);
        ProductColorModel color = color(10L, "#111111", "Black", otherProduct);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productColorRepository.findById(10L)).thenReturn(Optional.of(color));
        UpdateProductColorRequest request = new UpdateProductColorRequest("Dark", null);

        assertThatThrownBy(() -> productService.updateProductColor(1L, 10L, request))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("This color does not belongs to this product");
    }

    @Test
    void updateProductColor_returnsCorrectNotFoundMessage() {
        ProductModel product = product(1L);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productColorRepository.findById(10L)).thenReturn(Optional.empty());
        UpdateProductColorRequest request = new UpdateProductColorRequest("Dark", null);

        assertThatThrownBy(() -> productService.updateProductColor(1L, 10L, request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Product Color not found!");
    }

    @Test
    void addProductAssets_attachesAssetsAndMarksThemAssigned() {
        ProductModel product = product(1L);
        AssetModel first = asset(10L);
        AssetModel second = asset(11L);
        AddProductAssetRequest request = new AddProductAssetRequest(List.of(10L, 11L));

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(assetRepository.countByIdIn(request.assetIds())).thenReturn(2L);
        when(assetRepository.findByIdInAndIsAssignedTrue(request.assetIds())).thenReturn(List.of());
        when(assetRepository.getReferenceById(10L)).thenReturn(first);
        when(assetRepository.getReferenceById(11L)).thenReturn(second);
        when(productAssetRepository.saveAllAndFlush(anyList())).thenAnswer(invocation -> invocation.getArgument(0));
        when(productAssetMapper.toResponse(any(ProductAssetModel.class)))
                .thenReturn(new ProductAssetResponse(100L, null), new ProductAssetResponse(101L, null));

        List<ProductAssetResponse> response = productService.addProductAssets(1L, request);

        assertThat(response).extracting(ProductAssetResponse::id).containsExactly(100L, 101L);
        assertThat(product.getProductAssets()).hasSize(2);
        assertThat(first.getIsAssigned()).isTrue();
        assertThat(second.getIsAssigned()).isTrue();
    }

    @Test
    void addProductAssets_rejectsMissingAsset() {
        ProductModel product = product(1L);
        AddProductAssetRequest request = new AddProductAssetRequest(List.of(10L));

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(assetRepository.countByIdIn(request.assetIds())).thenReturn(0L);

        assertThatThrownBy(() -> productService.addProductAssets(1L, request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("One or more assets not found!");
        verify(productAssetRepository, never()).saveAllAndFlush(anyList());
    }

    @Test
    void addProductAssets_rejectsAlreadyAssignedAsset() {
        ProductModel product = product(1L);
        AssetModel assigned = asset(10L);
        assigned.setIsAssigned(true);
        AddProductAssetRequest request = new AddProductAssetRequest(List.of(10L));

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(assetRepository.countByIdIn(request.assetIds())).thenReturn(1L);
        when(assetRepository.findByIdInAndIsAssignedTrue(request.assetIds())).thenReturn(List.of(assigned));

        assertThatThrownBy(() -> productService.addProductAssets(1L, request))
                .isInstanceOf(ResourceAlreadyExistsException.class)
                .hasMessageContaining("already assigned to other product assets!");
        verify(productAssetRepository, never()).saveAllAndFlush(anyList());
    }

    @Test
    void deleteProductAsset_deletesJoinBeforeAsset() {
        ProductModel product = product(1L);
        AssetModel asset = asset(10L);
        ProductAssetModel productAsset = productAsset(100L, product, asset);

        when(productRepository.existsById(1L)).thenReturn(true);
        when(productAssetRepository.findById(100L)).thenReturn(Optional.of(productAsset));

        productService.deleteProductAsset(1L, 100L);

        InOrder inOrder = inOrder(productAssetRepository, assetService);
        inOrder.verify(productAssetRepository).delete(productAsset);
        inOrder.verify(assetService).deleteAsset(10L);
    }

    @Test
    void deleteProductAsset_rejectsAssetFromAnotherProduct() {
        ProductModel product = product(1L);
        ProductModel otherProduct = product(2L);
        ProductAssetModel productAsset = productAsset(100L, otherProduct, asset(10L));

        when(productRepository.existsById(1L)).thenReturn(true);
        when(productAssetRepository.findById(100L)).thenReturn(Optional.of(productAsset));

        assertThatThrownBy(() -> productService.deleteProductAsset(1L, 100L))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("This asset does not belongs to this product!");
        verify(assetService, never()).deleteAsset(anyLong());
    }

    @Test
    void deleteProductAsset_rejectsMissingProduct() {
        when(productRepository.existsById(1L)).thenReturn(false);

        assertThatThrownBy(() -> productService.deleteProductAsset(1L, 100L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Product not found!");
        verify(productAssetRepository, never()).delete(any(ProductAssetModel.class));
    }

    private CategoryModel category(int id) {
        CategoryModel category = new CategoryModel();
        ReflectionTestUtils.setField(category, "id", id);
        category.setName("beverages");
        return category;
    }

    private SubCategoryModel subCategory(int id, CategoryModel category) {
        SubCategoryModel subCategory = new SubCategoryModel();
        ReflectionTestUtils.setField(subCategory, "id", id);
        subCategory.setName("coffee");
        subCategory.setCategory(category);
        return subCategory;
    }

    private AssetModel asset(Long id) {
        AssetModel asset = new AssetModel();
        ReflectionTestUtils.setField(asset, "id", id);
        asset.setUrl("https://cdn.test/" + id);
        asset.setFileId("file-" + id);
        asset.setAssetType(AssetType.IMAGE);
        return asset;
    }

    private ProductAssetModel productAsset(Long id, ProductModel product, AssetModel asset) {
        ProductAssetModel productAsset = new ProductAssetModel();
        ReflectionTestUtils.setField(productAsset, "id", id);
        productAsset.setProduct(product);
        productAsset.setAsset(asset);
        return productAsset;
    }

    private ProductModel product(Long id) {
        ProductModel product = new ProductModel();
        ReflectionTestUtils.setField(product, "id", id);
        product.setTitle("Arabica Beans");
        product.setSlug("slug" + id);
        product.setDetails("Details");
        product.setMinPrice(100);
        product.setIsPublished(true);
        product.setCategory(category(1));
        product.setSubCategory(subCategory(2, product.getCategory()));
        return product;
    }

    private ProductVariantModel variant(Long id, ProductModel product, int price, float size) {
        ProductVariantModel variant = new ProductVariantModel(ProductSizeUnit.CM, 100, price + 1000, price, size, 5);
        ReflectionTestUtils.setField(variant, "id", id);
        variant.setProduct(product);
        return variant;
    }

    private ProductColorModel color(Long id, String color, String label, ProductModel product) {
        ProductColorModel model = new ProductColorModel(color, label);
        ReflectionTestUtils.setField(model, "id", id);
        model.setProduct(product);
        return model;
    }

    private ProductResponse productResponse(Long id, String title) {
        return new ProductResponse(id, title, "Details", "slug", null, null, List.of(), List.of(), List.of(), null, null);
    }

    private ProductSummary summary(ProductModel product) {
        return new ProductSummary(product.getId(), product.getTitle(), product.getDetails(), product.getSlug(), null, null);
    }

    private ProductVariantResponse variantResponse(ProductVariantModel variant) {
        return new ProductVariantResponse(variant.getId(), variant.getStock(), variant.getPrice(), variant.getComparePrice(), variant.getWeight(), variant.getSize(), variant.getUnit());
    }

    private ProductColorResponse colorResponse(ProductColorModel color) {
        return new ProductColorResponse(color.getId(), color.getColor(), color.getLabel());
    }

    private com.firdauscollective.backend.dtos.product.ProductListingResponse productListing() {
        return new com.firdauscollective.backend.dtos.product.ProductListingResponse(1L, "Arabica Beans", "slug1", 100, 1L, 1L, "https://cdn.test/image");
    }
}
