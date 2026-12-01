package com.firdauscollective.backend.services;

import com.firdauscollective.backend.core.exceptions.BadRequestException;
import com.firdauscollective.backend.core.exceptions.ResourceAlreadyExistsException;
import com.firdauscollective.backend.core.exceptions.ResourceNotFoundException;
import com.firdauscollective.backend.dtos.product.AddProductAssetRequest;
import com.firdauscollective.backend.dtos.product.ProductAssetResponse;
import com.firdauscollective.backend.mappers.ProductAssetMapper;
import com.firdauscollective.backend.models.AssetModel;
import com.firdauscollective.backend.models.ProductAssetModel;
import com.firdauscollective.backend.models.ProductModel;
import com.firdauscollective.backend.repositories.AssetRepository;
import com.firdauscollective.backend.repositories.ProductAssetRepository;
import com.firdauscollective.backend.repositories.ProductRepository;
import com.firdauscollective.backend.utils.enums.AssetType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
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
class ProductAssetServiceTest {

    @Mock
    private AssetService assetService;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private AssetRepository assetRepository;

    @Mock
    private ProductAssetRepository productAssetRepository;

    @Mock
    private ProductAssetMapper productAssetMapper;

    @InjectMocks
    private ProductAssetService productAssetService;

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

        List<ProductAssetResponse> response = productAssetService.addProductAssets(1L, request);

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

        assertThatThrownBy(() -> productAssetService.addProductAssets(1L, request))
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

        assertThatThrownBy(() -> productAssetService.addProductAssets(1L, request))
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

        productAssetService.deleteProductAsset(1L, 100L);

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

        assertThatThrownBy(() -> productAssetService.deleteProductAsset(1L, 100L))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("This asset does not belongs to this product!");
        verify(assetService, never()).deleteAsset(anyLong());
    }

    @Test
    void deleteProductAsset_rejectsMissingProduct() {
        when(productRepository.existsById(1L)).thenReturn(false);

        assertThatThrownBy(() -> productAssetService.deleteProductAsset(1L, 100L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Product not found!");
        verify(productAssetRepository, never()).delete(any(ProductAssetModel.class));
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
        return product;
    }
}
