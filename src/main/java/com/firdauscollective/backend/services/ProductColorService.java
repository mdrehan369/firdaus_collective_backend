package com.firdauscollective.backend.services;

import com.firdauscollective.backend.core.exceptions.BadRequestException;
import com.firdauscollective.backend.core.exceptions.ResourceAlreadyExistsException;
import com.firdauscollective.backend.core.exceptions.ResourceNotFoundException;
import com.firdauscollective.backend.dtos.product.ProductColorResponse;
import com.firdauscollective.backend.dtos.product.UpdateProductColorRequest;
import com.firdauscollective.backend.mappers.ProductColorMapper;
import com.firdauscollective.backend.models.ProductColorModel;
import com.firdauscollective.backend.models.ProductModel;
import com.firdauscollective.backend.repositories.*;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
public class ProductColorService {


    private final ProductRepository productRepository;
    private final ProductColorRepository productColorRepository;

    private final ProductColorMapper productColorMapper;

    public ProductColorService(
            ProductRepository productRepository,
            ProductColorRepository productColorRepository,
            ProductColorMapper productColorMapper
    ) {
        this.productRepository = productRepository;
        this.productColorRepository = productColorRepository;
        this.productColorMapper = productColorMapper;
    }

    @Transactional
    public ProductColorResponse updateProductColor(Long productId, Long productColorId, UpdateProductColorRequest request) {
        Optional<ProductModel> productExists = this.productRepository.findById(productId);
        if(productExists.isEmpty())
            throw new ResourceNotFoundException("Product not found!");

        Optional<ProductColorModel> colorExists = this.productColorRepository.findById(productColorId);
        if(colorExists.isEmpty())
            throw new ResourceNotFoundException("Product Color not found!");

        ProductColorModel color = colorExists.get();

        if(!Objects.equals(color.getProduct().getId(), productId))
            throw new BadRequestException("This color does not belongs to this product");

        List<ProductColorModel> allColors = this.productColorRepository.findByProduct_Id(productId);

        for(ProductColorModel c: allColors) {
            if(Objects.equals(c.getId(), productColorId)) continue;
            if(request.color() != null && Objects.equals(c.getColor(), request.color()))
                throw new ResourceAlreadyExistsException("Product color with this color already exists!");

            if(request.label() != null && Objects.equals(c.getLabel(), request.label()))
                throw new ResourceAlreadyExistsException("Product color with label already exists!");
        }

        if(request.color() != null)
            color.setColor(request.color());

        if(request.label() != null)
            color.setLabel(request.label());

        ProductColorModel updatedColor = this.productColorRepository.save(color);

        return this.productColorMapper.toResponse(updatedColor);
    }

    @Transactional
    public void deleteProductColor(Long productId, Long productColorId) {
        Optional<ProductModel> productExists = this.productRepository.findById(productId);
        if(productExists.isEmpty())
            throw new ResourceNotFoundException("Product not found!");

        Optional<ProductColorModel> colorExists = this.productColorRepository.findById(productColorId);
        if(colorExists.isEmpty())
            throw new ResourceNotFoundException("Product Color not found!");

        ProductColorModel color = colorExists.get();

        if(!Objects.equals(color.getProduct().getId(), productId))
            throw new BadRequestException("This color does not belongs to this product");

        ProductModel product = productExists.get();

        if(product.getProductColors().size() <= 1)
            throw new BadRequestException("Cannot delete the last product color!");

        product.getProductColors().remove(color);
    }

}
