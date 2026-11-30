package com.firdauscollective.backend.controllers.admin;

import com.firdauscollective.backend.dtos.common.PagedResponse;
import com.firdauscollective.backend.dtos.common.PaginationRequest;
import com.firdauscollective.backend.dtos.product.*;
import com.firdauscollective.backend.services.ProductService;
import com.firdauscollective.backend.utils.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/products")
@Tag(name = "Admin - Products", description = "Product, variant, and color management endpoints")
public class ProductController {
    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @Operation(
            operationId = "createProduct",
            summary = "Create a product",
            description = "Creates a product with variants, colors, and uploaded assets. The primary asset is used as the listing image."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Product created"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Invalid request body or subcategory does not belong to category",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "Category, subcategory, or asset not found",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "409",
                    description = "Duplicate title or assets already assigned to another product",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class)))
    })
    @PostMapping
    public ApiResponse<ProductResponse> createProduct(@Valid @RequestBody CreateProductRequest request) {
        ProductResponse response = this.productService.createProduct(request);
        return new ApiResponse<>(HttpStatus.CREATED, "Created!", response);
    }

    @Operation(
            operationId = "listProducts",
            summary = "List published products",
            description = "Returns a paginated list of published products with variant count, color count, and primary image URL. Search matches product titles."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Products fetched successfully")
    })
    @Parameter(
            name = "search",
            description = "Case-insensitive title search",
            example = "arabica"
    )
    @Parameter(
            name = "sortBy",
            description = "Allowed sort fields: title, minPrice, createdAt. Defaults to createdAt.",
            schema = @Schema(allowableValues = {"title", "minPrice", "createdAt"})
    )
    @GetMapping
    public ApiResponse<PagedResponse<ProductListingResponse>> getProducts(
            @ParameterObject @ModelAttribute PaginationRequest paginationRequest) {
        PagedResponse<ProductListingResponse> responses = this.productService.getProducts(paginationRequest);
        return new ApiResponse<>(HttpStatus.OK, "Fetched!", responses);
    }

    @Operation(
            operationId = "getProductById",
            summary = "Get a product by ID",
            description = "Returns the full product including variants, colors, assets, category, and subcategory. Unpublished products are still returned."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Product fetched successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "Product not found",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class)))
    })
    @GetMapping("/{productId}")
    public ApiResponse<ProductResponse> getProductById(
            @Parameter(name = "productId", description = "Product identifier", example = "1", required = true)
            @PathVariable Long productId) {
        ProductResponse response = this.productService.getProductById(productId);
        return new ApiResponse<>(HttpStatus.OK, "Fetched!", response);
    }

    @Operation(
            operationId = "updateProduct",
            summary = "Update a product",
            description = "Partially updates product fields. Include categoryId and subCategoryId together when changing either one."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Product updated"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Invalid request body or subcategory does not belong to category",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "Product, category, or subcategory not found",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "409",
                    description = "Product title already exists",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class)))
    })
    @PatchMapping("/{productId}")
    public ApiResponse<ProductSummary> updateProduct(
            @Parameter(name = "productId", description = "Product identifier", example = "1", required = true)
            @PathVariable Long productId,
            @Valid @RequestBody UpdateProductRequest request) {
        ProductSummary updatedProduct = this.productService.updateProduct(productId, request);
        return new ApiResponse<>(HttpStatus.OK, "Updated!", updatedProduct);
    }

    @Operation(
            operationId = "updateProductVariant",
            summary = "Update a product variant",
            description = "Partially updates a variant. Changing the price recalculates the parent product minimum price."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Product variant updated"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Invalid request body or variant does not belong to product",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "Product or variant not found",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "409",
                    description = "Variant with this size and unit already exists",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class)))
    })
    @PatchMapping("/{productId}/variants/{variantId}")
    public ApiResponse<ProductVariantResponse> updateProductVariant(
            @Parameter(name = "productId", description = "Product identifier", example = "1", required = true)
            @PathVariable Long productId,
            @Parameter(name = "variantId", description = "Product variant identifier", example = "1", required = true)
            @PathVariable Long variantId,
            @Valid @RequestBody UpdateProductVariantRequest request) {
        ProductVariantResponse updatedProductVariant = this.productService.updateProductVariant(productId, variantId, request);
        return new ApiResponse<>(HttpStatus.OK, "Updated!", updatedProductVariant);
    }

    @Operation(
            operationId = "updateProductColor",
            summary = "Update a product color",
            description = "Partially updates a product color. An empty body leaves the color unchanged."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Product color updated"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Invalid request body or color does not belong to product",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "Product or color not found",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "409",
                    description = "Product color or label already exists on this product",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class)))
    })
    @PatchMapping("/{productId}/colors/{colorId}")
    public ApiResponse<ProductColorResponse> updateProductColor(
            @Parameter(name = "productId", description = "Product identifier", example = "1", required = true)
            @PathVariable Long productId,
            @Parameter(name = "colorId", description = "Product color identifier", example = "1", required = true)
            @PathVariable Long colorId,
            @Valid @RequestBody UpdateProductColorRequest request) {
        ProductColorResponse updatedProductColor = this.productService.updateProductColor(productId, colorId, request);
        return new ApiResponse<>(HttpStatus.OK, "Updated!", updatedProductColor);
    }

    @Operation(
            operationId = "addProductAssets",
            summary = "Attach assets to a product",
            description = "Attaches uploaded assets to an existing product. Assets cannot already be assigned to another product."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Assets added"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Invalid request body or duplicate asset identifiers",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "Product or asset not found",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "409",
                    description = "Asset already assigned to another product",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class)))
    })
    @PostMapping("/{productId}/assets")
    public ApiResponse<List<ProductAssetResponse>> addProductAssets(
            @Parameter(name = "productId", description = "Product identifier", example = "1", required = true)
            @PathVariable Long productId,
            @Valid @RequestBody AddProductAssetRequest request) {
        List<ProductAssetResponse> addedAssets = this.productService.addProductAssets(productId, request);
        return new ApiResponse<>(HttpStatus.OK, "Added!", addedAssets);
    }

    @Operation(
            operationId = "deleteProductAsset",
            summary = "Delete a product asset",
            description = "Deletes an asset attachment, removes the uploaded file, and deletes the asset record."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "204",
                    description = "Product asset deleted",
                    content = @Content),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Asset does not belong to this product",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "Product or product asset not found",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class)))
    })
    @DeleteMapping("/{productId}/assets/{productAssetId}")
    public ApiResponse<Void> deleteProductAsset(
            @Parameter(name = "productId", description = "Product identifier", example = "1", required = true)
            @PathVariable Long productId,
            @Parameter(name = "productAssetId", description = "Product asset identifier", example = "1", required = true)
            @PathVariable Long productAssetId
    ) {
        this.productService.deleteProductAsset(productId, productAssetId);
        return new ApiResponse<>(HttpStatus.NO_CONTENT, "Deleted!", null);
    }
}
