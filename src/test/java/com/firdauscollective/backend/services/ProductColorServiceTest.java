package com.firdauscollective.backend.services;

import com.firdauscollective.backend.core.exceptions.BadRequestException;
import com.firdauscollective.backend.core.exceptions.ResourceAlreadyExistsException;
import com.firdauscollective.backend.core.exceptions.ResourceNotFoundException;
import com.firdauscollective.backend.dtos.product.ProductColorResponse;
import com.firdauscollective.backend.dtos.product.UpdateProductColorRequest;
import com.firdauscollective.backend.mappers.ProductColorMapper;
import com.firdauscollective.backend.models.ProductColorModel;
import com.firdauscollective.backend.models.ProductModel;
import com.firdauscollective.backend.repositories.ProductColorRepository;
import com.firdauscollective.backend.repositories.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductColorServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private ProductColorRepository productColorRepository;

    @Mock
    private ProductColorMapper productColorMapper;

    @InjectMocks
    private ProductColorService productColorService;

    @Test
    void updateProductColor_usesValueEqualityForDuplicateDetection() {
        ProductModel product = product(1L);
        ProductColorModel color = color(10L, "#111111", "Black", product);
        ProductColorModel other = color(11L, "#FFFFFF", "White", product);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productColorRepository.findById(10L)).thenReturn(Optional.of(color));
        when(productColorRepository.findByProduct_Id(1L)).thenReturn(List.of(color, other));
        UpdateProductColorRequest request = new UpdateProductColorRequest(null, new String("#FFFFFF"));

        assertThatThrownBy(() -> productColorService.updateProductColor(1L, 10L, request))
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

        productColorService.updateProductColor(1L, 10L, request);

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

        assertThatThrownBy(() -> productColorService.updateProductColor(1L, 10L, request))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("This color does not belongs to this product");
    }

    @Test
    void updateProductColor_returnsCorrectNotFoundMessage() {
        ProductModel product = product(1L);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productColorRepository.findById(10L)).thenReturn(Optional.empty());
        UpdateProductColorRequest request = new UpdateProductColorRequest("Dark", null);

        assertThatThrownBy(() -> productColorService.updateProductColor(1L, 10L, request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Product Color not found!");
    }

    @Test
    void deleteProductColor_deletesColor() {
        ProductModel product = product(1L);
        ProductColorModel color = color(10L, "#111111", "Black", product);
        ProductColorModel other = color(11L, "#FFFFFF", "White", product);
        product.addColor(color);
        product.addColor(other);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productColorRepository.findById(10L)).thenReturn(Optional.of(color));

        productColorService.deleteProductColor(1L, 10L);

        assertThat(product.getProductColors()).containsExactly(other);
    }

    @Test
    void deleteProductColor_rejectsLastColor() {
        ProductModel product = product(1L);
        ProductColorModel color = color(10L, "#111111", "Black", product);
        product.addColor(color);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productColorRepository.findById(10L)).thenReturn(Optional.of(color));

        assertThatThrownBy(() -> productColorService.deleteProductColor(1L, 10L))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Cannot delete the last product color!");
        assertThat(product.getProductColors()).containsExactly(color);
    }

    @Test
    void deleteProductColor_rejectsMissingProduct() {
        when(productRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productColorService.deleteProductColor(1L, 10L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Product not found!");
        verify(productColorRepository, never()).delete(org.mockito.ArgumentMatchers.any(ProductColorModel.class));
    }

    @Test
    void deleteProductColor_rejectsMissingColor() {
        ProductModel product = product(1L);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productColorRepository.findById(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productColorService.deleteProductColor(1L, 10L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Product Color not found!");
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

    private ProductColorModel color(Long id, String color, String label, ProductModel product) {
        ProductColorModel model = new ProductColorModel(color, label);
        ReflectionTestUtils.setField(model, "id", id);
        model.setProduct(product);
        return model;
    }

    private ProductColorResponse colorResponse(ProductColorModel color) {
        return new ProductColorResponse(color.getId(), color.getColor(), color.getLabel());
    }
}
