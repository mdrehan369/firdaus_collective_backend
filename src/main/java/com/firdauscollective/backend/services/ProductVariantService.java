package com.firdauscollective.backend.services;

import com.firdauscollective.backend.core.exceptions.BadRequestException;
import com.firdauscollective.backend.core.exceptions.ResourceAlreadyExistsException;
import com.firdauscollective.backend.core.exceptions.ResourceNotFoundException;
import com.firdauscollective.backend.dtos.product.ProductVariantResponse;
import com.firdauscollective.backend.dtos.product.UpdateProductVariantRequest;
import com.firdauscollective.backend.mappers.ProductVariantMapper;
import com.firdauscollective.backend.models.ProductModel;
import com.firdauscollective.backend.models.ProductVariantModel;
import com.firdauscollective.backend.repositories.*;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.Objects;
import java.util.Optional;

@Service
public class ProductVariantService {

    private final ProductRepository productRepository;
    private final ProductVariantRepository productVariantRepository;

    private final ProductVariantMapper productVariantMapper;

    public ProductVariantService(
            ProductRepository productRepository,
            ProductVariantRepository productVariantRepository,
            ProductVariantMapper productVariantMapper
    ) {
        this.productRepository = productRepository;
        this.productVariantRepository = productVariantRepository;
        this.productVariantMapper = productVariantMapper;
    }

    @Transactional
    public ProductVariantResponse updateProductVariant(Long productId, Long variantId, UpdateProductVariantRequest request) {
        Optional<ProductModel> productExists = this.productRepository.findById(productId);
        if(productExists.isEmpty())
            throw new ResourceNotFoundException("Product not found!");

        Optional<ProductVariantModel> variantExists = this.productVariantRepository.findById(variantId);
        if(variantExists.isEmpty())
            throw new ResourceNotFoundException("Product Variant not found!");

        ProductVariantModel variant = variantExists.get();

        if(!Objects.equals(variant.getProduct().getId(), productId))
            throw new BadRequestException("This variant does not belongs to this product");

        if(request.stock() != null)
            variant.setStock(request.stock());

        if(request.size() != null)
            variant.setSize(request.size());

        if(request.price() != null)
            variant.setPrice(request.price());

        if(request.comparePrice() != null)
            variant.setComparePrice(request.comparePrice());

        if(request.weight() != null)
            variant.setWeight(request.weight());

        if(request.unit() != null)
            variant.setUnit(request.unit());

        if(variant.getPrice() > variant.getComparePrice())
            throw new BadRequestException("Compare price cannot be less than price");

        boolean variantWithSizeAndUnitExists = this.productVariantRepository.existsByProductIdAndUnitAndSizeAndIdNot(productId, variant.getUnit(), variant.getSize(), variantId);
        if(variantWithSizeAndUnitExists)
            throw new ResourceAlreadyExistsException("Variant with this size and unit already exists!");

        if(request.price() != null) {
            ProductModel product = variant.getProduct();
            int minPrice = product.getProductVariants()
                    .stream()
                    .map(ProductVariantModel::getPrice)
                    .filter(Objects::nonNull)
                    .min(Integer::compareTo)
                    .orElseThrow();
            product.setMinPrice(minPrice);
            this.productRepository.save(product);
        }

        ProductVariantModel updatedVariant = this.productVariantRepository.save(variant);
        return this.productVariantMapper.toResponse(updatedVariant);
    }

    @Transactional
    public void deleteProductVariant(Long productId, Long variantId) {
        Optional<ProductModel> productExists = this.productRepository.findById(productId);
        if(productExists.isEmpty())
            throw new ResourceNotFoundException("Product not found!");

        Optional<ProductVariantModel> variantExists = this.productVariantRepository.findById(variantId);
        if(variantExists.isEmpty())
            throw new ResourceNotFoundException("Product Variant not found!");

        ProductVariantModel variant = variantExists.get();

        if(!Objects.equals(variant.getProduct().getId(), productId))
            throw new BadRequestException("This variant does not belongs to this product");

        ProductModel product = productExists.get();

        if(product.getProductVariants().size() <= 1)
            throw new BadRequestException("Cannot delete the last product variant!");

        product.getProductVariants().remove(variant);

        int minPrice = product.getProductVariants()
                .stream()
                .map(ProductVariantModel::getPrice)
                .filter(Objects::nonNull)
                .min(Integer::compareTo)
                .orElseThrow();

        product.setMinPrice(minPrice);
        this.productRepository.save(product);
    }

}
