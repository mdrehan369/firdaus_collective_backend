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
import com.firdauscollective.backend.repositories.*;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class ProductAssetService {

    private final AssetService assetService;
    private final ProductRepository productRepository;
    private final AssetRepository assetRepository;
    private final ProductAssetRepository productAssetRepository;

    private final ProductAssetMapper productAssetMapper;

    public ProductAssetService(
            AssetService assetService,
            ProductRepository productRepository,
            AssetRepository assetRepository,
            ProductAssetRepository productAssetRepository,
            ProductAssetMapper productAssetMapper
    ) {
        this.assetService = assetService;
        this.productRepository = productRepository;
        this.assetRepository = assetRepository;
        this.productAssetRepository = productAssetRepository;
        this.productAssetMapper = productAssetMapper;
    }


    @Transactional
    public List<ProductAssetResponse> addProductAssets(Long productId, AddProductAssetRequest request) {
        Optional<ProductModel> productExists = this.productRepository.findById(productId);
        if(productExists.isEmpty())
            throw new ResourceNotFoundException("Product not found!");

        ProductModel product = productExists.get();

        if(this.assetRepository.countByIdIn(request.assetIds()) < request.assetIds().size())
            throw new ResourceNotFoundException("One or more assets not found!");

        List<AssetModel> alreadyAssignedAssets = this.assetRepository.findByIdInAndIsAssignedTrue(request.assetIds());
        if(!alreadyAssignedAssets.isEmpty())
            throw new ResourceAlreadyExistsException("Assets with asset ids " + alreadyAssignedAssets.stream().map(AssetModel::getId).toList() + "are already assigned to other product assets!");

        List<ProductAssetModel> productAssetModelArrayList = new ArrayList<>();

        for(Long c: request.assetIds()) {
            AssetModel assetProxy = this.assetRepository.getReferenceById(c);
            ProductAssetModel pa = new ProductAssetModel();
            pa.setAsset(assetProxy);
            product.addProductAsset(pa);
            assetProxy.setIsAssigned(true);
            productAssetModelArrayList.add(pa);
        }

        List<ProductAssetModel> saved = this.productAssetRepository.saveAllAndFlush(productAssetModelArrayList);
        return saved.stream().map(this.productAssetMapper::toResponse).toList();
    }

    @Transactional
    public void deleteProductAsset(Long productId, Long productAssetId) {
        boolean productExists = this.productRepository.existsById(productId);
        if(!productExists)
            throw new ResourceNotFoundException("Product not found!");

        Optional<ProductAssetModel> assetExists = this.productAssetRepository.findById(productAssetId);

        if(assetExists.isEmpty())
            throw new ResourceNotFoundException("Product asset not found!");

        ProductAssetModel pa = assetExists.get();
        if(!Objects.equals(pa.getProduct().getId(), productId))
            throw new BadRequestException("This asset does not belongs to this product!");

        AssetModel asset = pa.getAsset();
        this.productAssetRepository.delete(pa);
        this.assetService.deleteAsset(asset.getId());
    }

}
