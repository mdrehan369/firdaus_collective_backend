package com.firdauscollective.backend.services;

import com.firdauscollective.backend.core.exceptions.BadRequestException;
import com.firdauscollective.backend.core.exceptions.ResourceAlreadyExistsException;
import com.firdauscollective.backend.core.exceptions.ResourceNotFoundException;
import com.firdauscollective.backend.dtos.common.PagedResponse;
import com.firdauscollective.backend.dtos.common.PaginationRequest;
import com.firdauscollective.backend.dtos.product.*;
import com.firdauscollective.backend.mappers.ProductAssetMapper;
import com.firdauscollective.backend.mappers.ProductColorMapper;
import com.firdauscollective.backend.mappers.ProductMapper;
import com.firdauscollective.backend.mappers.ProductVariantMapper;
import com.firdauscollective.backend.models.*;
import com.firdauscollective.backend.repositories.*;
import com.firdauscollective.backend.utils.UtilityMethods;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class ProductService {

    private final AssetService assetService;

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final AssetRepository assetRepository;
    private final ProductAssetRepository productAssetRepository;
    private final SubCategoryRepository subCategoryRepository;
    private final ProductVariantRepository productVariantRepository;
    private final ProductColorRepository productColorRepository;

    private final ProductMapper productMapper;
    private final ProductVariantMapper productVariantMapper;
    private final ProductColorMapper productColorMapper;
    private final ProductAssetMapper productAssetMapper;
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("title", "createdAt", "minPrice");
    private static final String DEFAULT_SORT_FIELD = "createdAt";

    public ProductService(
            AssetService assetService, ProductRepository productRepository,
            CategoryRepository categoryRepository,
            AssetRepository assetRepository,
            ProductAssetRepository productAssetRepository,
            SubCategoryRepository subCategoryRepository,
            ProductVariantRepository productVariantRepository,
            ProductColorRepository productColorRepository,
            ProductMapper productMapper,
            ProductVariantMapper productVariantMapper,
            ProductColorMapper productColorMapper,
            ProductAssetMapper productAssetMapper
    ) {
        this.assetService = assetService;
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.assetRepository = assetRepository;
        this.productAssetRepository = productAssetRepository;
        this.subCategoryRepository = subCategoryRepository;
        this.productVariantRepository = productVariantRepository;
        this.productColorRepository = productColorRepository;
        this.productMapper = productMapper;
        this.productVariantMapper = productVariantMapper;
        this.productColorMapper = productColorMapper;
        this.productAssetMapper = productAssetMapper;
    }

    @Transactional
    public ProductResponse createProduct(CreateProductRequest request) {
        boolean categoryExists = this.categoryRepository.existsById(request.categoryId());
        if(!categoryExists)
            throw new ResourceNotFoundException("No category found");

        Optional<SubCategoryModel> subCategory = this.subCategoryRepository.findById(request.subCategoryId());
        if(subCategory.isEmpty())
            throw new ResourceNotFoundException("No sub category found");

        CategoryModel category = subCategory.get().getCategory();
        if(category.getId() != request.categoryId())
            throw new BadRequestException("This subcategory does not belong to this category");

        if(this.assetRepository.countByIdIn(request.assetIds()) < request.assetIds().size())
            throw new ResourceNotFoundException("One or more assets not found!");

        boolean productWithTitleExists = this.productRepository.existsByTitle(request.title());
        if(productWithTitleExists)
            throw new ResourceAlreadyExistsException("Product with this title already exists!");

        List<AssetModel> alreadyAssignedAssets = this.assetRepository.findByIdInAndIsAssignedTrue(request.assetIds());
        if(!alreadyAssignedAssets.isEmpty())
            throw new ResourceAlreadyExistsException("Assets with asset ids " + alreadyAssignedAssets.stream().map(AssetModel::getId).toList() + "are already assigned to other product assets!");

        ProductModel product = new ProductModel();
        product.setSlug(UtilityMethods.generateRandomString(20));
        product.setTitle(request.title());
        product.setCategory(category);
        product.setSubCategory(subCategory.get());
        product.setDetails(request.details());

        int minPrice = request.variants().get(0).price();

        for(CreateProductVariantRequest v: request.variants()) {
            ProductVariantModel pv = new ProductVariantModel(
                    v.unit(),
                    v.weight(),
                    v.comparePrice(),
                    v.price(),
                    v.size(),
                    v.stock()
            );

            minPrice = Math.min(minPrice, v.price());
            product.addVariant(pv);
        }

        product.setMinPrice(minPrice);

        for(CreateProductColorRequest c: request.colors()) {
            ProductColorModel pc = new ProductColorModel(
                    c.color(),
                    c.label()
            );

            product.addColor(pc);
        }

        for(Long c: request.assetIds()) {
            AssetModel assetProxy = this.assetRepository.getReferenceById(c);
            assetProxy.setIsAssigned(true);
            ProductAssetModel pa = new ProductAssetModel();
            pa.setAsset(assetProxy);
            if(Objects.equals(request.primaryAssetId(), c))
                pa.setIsPrimary(true);
            product.addProductAsset(pa);
        }

        ProductModel savedProduct = this.productRepository.save(product);
        return this.productMapper.toResponse(savedProduct);
    }

    public PagedResponse<ProductListingResponse> getProducts(PaginationRequest pagination) {
        Page<ProductListingResponse> productPage = this.productRepository.findProductListing(pagination.search(), pagination.toPageable(ALLOWED_SORT_FIELDS, DEFAULT_SORT_FIELD));
        List<ProductListingResponse> items = productPage.getContent()
                .stream()
                .toList();

        return new PagedResponse<>(
                items,
                pagination.page(),
                pagination.limit(),
                productPage.getTotalElements(),
                productPage.getTotalPages(),
                productPage.hasNext(),
                productPage.hasPrevious()
        );
    }

    @Transactional
    public ProductSummary updateProduct(Long productId, UpdateProductRequest request) {
         Optional<ProductModel> productExists = this.productRepository.findById(productId);
         if(productExists.isEmpty())
             throw new ResourceNotFoundException("Product not found!");

         ProductModel product = productExists.get();

         if(request.isPublished() != null)
             product.setIsPublished(request.isPublished());

         if(request.details() != null)
             product.setDetails(request.details());

         if(request.categoryId() != null) {
             Optional<CategoryModel> category = this.categoryRepository.findById(request.categoryId());
             if(category.isEmpty())
                 throw new ResourceNotFoundException("Category not found!");
             product.setCategory(category.get());
         }

         if(request.subCategoryId() != null) {
             Optional<SubCategoryModel> subCategory = this.subCategoryRepository.findById(request.subCategoryId());
             if(subCategory.isEmpty())
                 throw new ResourceNotFoundException("Sub category not found!");
             product.setSubCategory(subCategory.get());
         }

         if(product.getSubCategory().getCategory().getId() != product.getCategory().getId())
             throw new BadRequestException("This subcategory does not belongs to this category");

         if(request.title() != null && !request.title().equals(product.getTitle())) {
             boolean productExistsByTitle = this.productRepository.existsByTitle(request.title());
             if(productExistsByTitle)
                 throw new ResourceAlreadyExistsException("Product already exists with this title!");
             product.setTitle(request.title());
         }

          ProductModel updatedProduct = this.productRepository.save(product);
          return this.productMapper.toProductSummary(updatedProduct);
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
    public ProductResponse getProductById(Long productId) {
        Optional<ProductModel> productExists = this.productRepository.findById(productId);
        if(productExists.isEmpty())
            throw new ResourceNotFoundException("Product not found!");

        ProductModel product = productExists.get();

        return this.productMapper.toResponse(product);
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
