package com.firdauscollective.backend.services;

import com.firdauscollective.backend.core.exceptions.BadRequestException;
import com.firdauscollective.backend.core.exceptions.ResourceAlreadyExistsException;
import com.firdauscollective.backend.core.exceptions.ResourceNotFoundException;
import com.firdauscollective.backend.dtos.product.ProductVariantResponse;
import com.firdauscollective.backend.dtos.product.UpdateProductVariantRequest;
import com.firdauscollective.backend.mappers.ProductVariantMapper;
import com.firdauscollective.backend.models.ProductModel;
import com.firdauscollective.backend.models.ProductVariantModel;
import com.firdauscollective.backend.repositories.ProductRepository;
import com.firdauscollective.backend.repositories.ProductVariantRepository;
import com.firdauscollective.backend.utils.enums.ProductSizeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductVariantServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private ProductVariantRepository productVariantRepository;

    @Mock
    private ProductVariantMapper productVariantMapper;

    @InjectMocks
    private ProductVariantService productVariantService;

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

        productVariantService.updateProductVariant(1L, 10L, request);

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

        assertThatThrownBy(() -> productVariantService.updateProductVariant(1L, 10L, request))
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

        assertThatThrownBy(() -> productVariantService.updateProductVariant(1L, 10L, request))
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

        assertThatThrownBy(() -> productVariantService.updateProductVariant(1L, 10L, request))
                .isInstanceOf(ResourceAlreadyExistsException.class)
                .hasMessage("Variant with this size and unit already exists!");
    }

    @Test
    void deleteProductVariant_recalculatesParentMinimumPrice() {
        ProductModel product = product(1L);
        ProductVariantModel first = variant(10L, product, 100, 10F);
        ProductVariantModel second = variant(11L, product, 200, 20F);
        product.getProductVariants().add(first);
        product.getProductVariants().add(second);

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productVariantRepository.findById(10L)).thenReturn(Optional.of(first));

        productVariantService.deleteProductVariant(1L, 10L);

        assertThat(product.getProductVariants()).containsExactly(second);
        assertThat(product.getMinPrice()).isEqualTo(200);
        verify(productRepository).save(product);
    }

    @Test
    void deleteProductVariant_rejectsLastVariant() {
        ProductModel product = product(1L);
        ProductVariantModel variant = variant(10L, product, 100, 10F);
        product.getProductVariants().add(variant);

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productVariantRepository.findById(10L)).thenReturn(Optional.of(variant));

        assertThatThrownBy(() -> productVariantService.deleteProductVariant(1L, 10L))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Cannot delete the last product variant!");
        assertThat(product.getProductVariants()).containsExactly(variant);
        verify(productRepository, never()).save(product);
    }

    @Test
    void deleteProductVariant_rejectsMissingProduct() {
        when(productRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productVariantService.deleteProductVariant(1L, 10L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Product not found!");
        verify(productVariantRepository, never()).delete(org.mockito.ArgumentMatchers.any(ProductVariantModel.class));
    }

    @Test
    void deleteProductVariant_rejectsMissingVariant() {
        ProductModel product = product(1L);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productVariantRepository.findById(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productVariantService.deleteProductVariant(1L, 10L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Product Variant not found!");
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

    private ProductVariantModel variant(Long id, ProductModel product, int price, float size) {
        ProductVariantModel variant = new ProductVariantModel(ProductSizeUnit.CM, 100, price + 1000, price, size, 5);
        ReflectionTestUtils.setField(variant, "id", id);
        variant.setProduct(product);
        return variant;
    }

    private ProductVariantResponse variantResponse(ProductVariantModel variant) {
        return new ProductVariantResponse(variant.getId(), variant.getStock(), variant.getPrice(), variant.getComparePrice(), variant.getWeight(), variant.getSize(), variant.getUnit());
    }
}
