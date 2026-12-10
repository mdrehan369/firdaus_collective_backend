package com.firdauscollective.backend.services;

import com.firdauscollective.backend.core.exceptions.BadRequestException;
import com.firdauscollective.backend.core.exceptions.ResourceAlreadyExistsException;
import com.firdauscollective.backend.core.exceptions.ResourceNotFoundException;
import com.firdauscollective.backend.core.exceptions.UnauthorizedRequestException;
import com.firdauscollective.backend.dtos.category.CategorySummary;
import com.firdauscollective.backend.dtos.category.SubCategorySummary;
import com.firdauscollective.backend.dtos.common.PagedResponse;
import com.firdauscollective.backend.dtos.common.PaginationRequest;
import com.firdauscollective.backend.dtos.product.*;
import com.firdauscollective.backend.mappers.ProductColorMapper;
import com.firdauscollective.backend.mappers.ProductMapper;
import com.firdauscollective.backend.mappers.ProductVariantMapper;
import com.firdauscollective.backend.models.*;
import com.firdauscollective.backend.repositories.*;
import com.firdauscollective.backend.security.AccountPrincipal;
import com.firdauscollective.backend.utils.UtilityMethods;
import org.springframework.data.domain.Page;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class ProductService {

    private final AssetService assetService;

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final AssetRepository assetRepository;
    private final SubCategoryRepository subCategoryRepository;
    private final WishlistRepository wishlistRepository;

    private final ProductMapper productMapper;
    private final ProductVariantMapper productVariantMapper;
    private final ProductColorMapper productColorMapper;

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("title", "createdAt", "minPrice");
    private static final String DEFAULT_SORT_FIELD = "createdAt";

    public ProductService(
            AssetService assetService,
            ProductRepository productRepository,
            CategoryRepository categoryRepository,
            AssetRepository assetRepository,
            SubCategoryRepository subCategoryRepository,
            WishlistRepository wishlistRepository,
            ProductMapper productMapper,
            ProductVariantMapper productVariantMapper,
            ProductColorMapper productColorMapper
    ) {
        this.assetService = assetService;
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.assetRepository = assetRepository;
        this.subCategoryRepository = subCategoryRepository;
        this.wishlistRepository = wishlistRepository;
        this.productMapper = productMapper;
        this.productVariantMapper = productVariantMapper;
        this.productColorMapper = productColorMapper;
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
            throw new ResourceAlreadyExistsException("Assets with asset ids " + alreadyAssignedAssets.stream().map(AssetModel::getId).toList() + " are already assigned to other product assets!");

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
    public ProductResponse getProductById(Long productId) {
        Optional<ProductModel> productExists = this.productRepository.findById(productId);
        if(productExists.isEmpty())
            throw new ResourceNotFoundException("Product not found!");

        ProductModel product = productExists.get();

        return this.productMapper.toResponse(product);
    }

    @Transactional
    public void deleteProduct(Long productId) {
        Optional<ProductModel> productExists = this.productRepository.findById(productId);
        if(productExists.isEmpty())
            throw new ResourceNotFoundException("Product not found!");

        ProductModel product = productExists.get();
        List<Long> assetIds = product.getProductAssets()
                .stream()
                .map(ProductAssetModel::getAsset)
                .map(AssetModel::getId)
                .toList();

        this.productRepository.delete(product);
        this.productRepository.flush();

        for(Long assetId: assetIds) {
            this.assetService.deleteAsset(assetId);
        }
    }

    @Transactional(readOnly = true)
    public PagedResponse<ProductListingClientResponse> getClientProducts(PaginationRequest pagination) {
        Page<ProductModel> productPage = this.productRepository.findByTitleContainsAndIsPublishedTrue(
                pagination.search(),
                pagination.toPageable(ALLOWED_SORT_FIELDS, DEFAULT_SORT_FIELD)
        );
        List<ProductModel> products = productPage.getContent();
        List<Long> productIds = products.stream().map(ProductModel::getId).toList();

        boolean isAuthenticated = UtilityMethods.isAuthenticated();
        List<WishlistModel> wishlists = List.of();

        if(isAuthenticated) {
            AccountPrincipal account = (AccountPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            wishlists = this.wishlistRepository.findByProduct_IdInAndAccount_Id(productIds, account.getAccountId());
        }

        Map<Long, List<ProductVariantResponse>> variantsByProductId = productIds.isEmpty()
                ? Collections.emptyMap()
                : this.productRepository.findVariantsByProductIds(productIds).stream()
                        .collect(Collectors.groupingBy(
                                variant -> variant.getProduct().getId(),
                                Collectors.mapping(this.productVariantMapper::toResponse, Collectors.toList())
                        ));

        Map<Long, List<ProductColorResponse>> colorsByProductId = productIds.isEmpty()
                ? Collections.emptyMap()
                : this.productRepository.findColorsByProductIds(productIds).stream()
                        .collect(Collectors.groupingBy(
                                color -> color.getProduct().getId(),
                                Collectors.mapping(this.productColorMapper::toResponse, Collectors.toList())
                        ));

        Map<Long, String> primaryImageByProductId = productIds.isEmpty()
                ? Collections.emptyMap()
                : this.productRepository.findPrimaryAssetsByProductIds(productIds).stream()
                        .collect(Collectors.toMap(
                                productAsset -> productAsset.getProduct().getId(),
                                productAsset -> productAsset.getAsset().getUrl(),
                                (existing, replacement) -> existing
                        ));

        Map<Long, Boolean> wishlistByProductId = productIds.isEmpty() || !isAuthenticated
                ? Collections.emptyMap()
                : wishlists.stream()
                .collect(Collectors.toMap(
                        wl -> wl.getProduct().getId(),
                        wl -> true,
                        (existing, replacement) -> existing
                ));

        List<ProductListingClientResponse> items = products.stream()
                .map(p -> {
                    CategoryModel c = p.getCategory();
                    SubCategoryModel sc = p.getSubCategory();

//                    boolean wishlist = isAuthenticated && (finalWishlists.stream().filter(wl -> {
//                        if (wl.getProduct().getId() == p.getId()) return true;
//                        return false;
//                    }).count() != 0);

                    boolean wishlist = isAuthenticated ? wishlistByProductId.getOrDefault(p.getId(), false) : false;

                    return new ProductListingClientResponse(
                            p.getId(),
                            p.getTitle(),
                            p.getSlug(),
                            p.getMinPrice(),
                            new CategorySummary(c.getId(), c.getName(), c.getCreatedAt()),
                            new SubCategorySummary(sc.getId(), sc.getName(), sc.getCreatedAt()),
                            variantsByProductId.getOrDefault(p.getId(), List.of()),
                            colorsByProductId.getOrDefault(p.getId(), List.of()),
                            primaryImageByProductId.get(p.getId()),
                            wishlist
                    );
                })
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
    public FullProductResponse getFullProductBySlug(String slug) {
        Optional<ProductModel> productExists = this.productRepository.findBySlugAndIsPublishedTrue(slug);
        if(productExists.isEmpty())
            throw new ResourceNotFoundException("Product not found!");

        ProductModel product = productExists.get();
        return this.productMapper.toFullProduct(product);
    }

    @Transactional(readOnly = true)
    public PagedResponse<ProductListingClientResponse> getClientWishlistedProducts(PaginationRequest pagination) {

        boolean isAuthenticated = UtilityMethods.isAuthenticated();
        if(!isAuthenticated) throw new UnauthorizedRequestException("User needs to login to view their wishlists!");

        AccountPrincipal account = (AccountPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();

        List<WishlistModel> wishlists = this.wishlistRepository.findByAccount_Id(account.getAccountId());

        Page<ProductModel> productPage = this.productRepository.findByIdInAndTitleContainsAndIsPublishedTrue(
                wishlists.stream().map(wl -> wl.getProduct().getId()).toList(),
                pagination.search(),
                pagination.toPageable(ALLOWED_SORT_FIELDS, DEFAULT_SORT_FIELD)
        );
        List<ProductModel> products = productPage.getContent();
        List<Long> productIds = products.stream().map(ProductModel::getId).toList();

        Map<Long, List<ProductVariantResponse>> variantsByProductId = productIds.isEmpty()
                ? Collections.emptyMap()
                : this.productRepository.findVariantsByProductIds(productIds).stream()
                .collect(Collectors.groupingBy(
                        variant -> variant.getProduct().getId(),
                        Collectors.mapping(this.productVariantMapper::toResponse, Collectors.toList())
                ));

        Map<Long, List<ProductColorResponse>> colorsByProductId = productIds.isEmpty()
                ? Collections.emptyMap()
                : this.productRepository.findColorsByProductIds(productIds).stream()
                .collect(Collectors.groupingBy(
                        color -> color.getProduct().getId(),
                        Collectors.mapping(this.productColorMapper::toResponse, Collectors.toList())
                ));

        Map<Long, String> primaryImageByProductId = productIds.isEmpty()
                ? Collections.emptyMap()
                : this.productRepository.findPrimaryAssetsByProductIds(productIds).stream()
                .collect(Collectors.toMap(
                        productAsset -> productAsset.getProduct().getId(),
                        productAsset -> productAsset.getAsset().getUrl(),
                        (existing, replacement) -> existing
                ));

        List<ProductListingClientResponse> items = products.stream()
                .map(p -> {
                    CategoryModel c = p.getCategory();
                    SubCategoryModel sc = p.getSubCategory();

                    return new ProductListingClientResponse(
                            p.getId(),
                            p.getTitle(),
                            p.getSlug(),
                            p.getMinPrice(),
                            new CategorySummary(c.getId(), c.getName(), c.getCreatedAt()),
                            new SubCategorySummary(sc.getId(), sc.getName(), sc.getCreatedAt()),
                            variantsByProductId.getOrDefault(p.getId(), List.of()),
                            colorsByProductId.getOrDefault(p.getId(), List.of()),
                            primaryImageByProductId.get(p.getId()),
                            true
                    );
                })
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


}
