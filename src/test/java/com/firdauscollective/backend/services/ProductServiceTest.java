package com.firdauscollective.backend.services;

import com.firdauscollective.backend.core.exceptions.BadRequestException;
import com.firdauscollective.backend.core.exceptions.ResourceAlreadyExistsException;
import com.firdauscollective.backend.core.exceptions.ResourceNotFoundException;
import com.firdauscollective.backend.dtos.common.PagedResponse;
import com.firdauscollective.backend.dtos.common.PaginationRequest;
import com.firdauscollective.backend.dtos.product.CreateProductColorRequest;
import com.firdauscollective.backend.dtos.product.CreateProductRequest;
import com.firdauscollective.backend.dtos.product.CreateProductVariantRequest;
import com.firdauscollective.backend.dtos.product.ProductResponse;
import com.firdauscollective.backend.dtos.product.ProductSummary;
import com.firdauscollective.backend.dtos.product.UpdateProductRequest;
import com.firdauscollective.backend.mappers.ProductMapper;
import com.firdauscollective.backend.models.AssetModel;
import com.firdauscollective.backend.models.CategoryModel;
import com.firdauscollective.backend.models.ProductAssetModel;
import com.firdauscollective.backend.models.ProductModel;
import com.firdauscollective.backend.models.SubCategoryModel;
import com.firdauscollective.backend.repositories.AssetRepository;
import com.firdauscollective.backend.repositories.CategoryRepository;
import com.firdauscollective.backend.repositories.ProductRepository;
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
    private SubCategoryRepository subCategoryRepository;

    @Mock
    private ProductMapper productMapper;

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
    void deleteProduct_deletesProductThenAssetRecordsAndFiles() {
        ProductModel product = product(1L);
        AssetModel first = asset(10L);
        AssetModel second = asset(11L);
        ProductAssetModel firstProductAsset = new ProductAssetModel();
        firstProductAsset.setAsset(first);
        product.addProductAsset(firstProductAsset);
        ProductAssetModel secondProductAsset = new ProductAssetModel();
        secondProductAsset.setAsset(second);
        product.addProductAsset(secondProductAsset);

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        productService.deleteProduct(1L);

        InOrder inOrder = inOrder(productRepository, assetService);
        inOrder.verify(productRepository).delete(product);
        inOrder.verify(productRepository).flush();
        inOrder.verify(assetService).deleteAsset(10L);
        inOrder.verify(assetService).deleteAsset(11L);
    }

    @Test
    void deleteProduct_rejectsMissingProduct() {
        when(productRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.deleteProduct(1L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Product not found!");

        verify(assetService, never()).deleteAsset(anyLong());
        verify(productRepository, never()).delete(any(ProductModel.class));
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

    private ProductResponse productResponse(Long id, String title) {
        return new ProductResponse(id, title, "Details", "slug", null, null, List.of(), List.of(), List.of(), null, null);
    }

    private ProductSummary summary(ProductModel product) {
        return new ProductSummary(product.getId(), product.getTitle(), product.getDetails(), product.getSlug(), null, null);
    }

    private com.firdauscollective.backend.dtos.product.ProductListingResponse productListing() {
        return new com.firdauscollective.backend.dtos.product.ProductListingResponse(1L, "Arabica Beans", "slug1", 100, 1L, 1L, "https://cdn.test/image");
    }
}
