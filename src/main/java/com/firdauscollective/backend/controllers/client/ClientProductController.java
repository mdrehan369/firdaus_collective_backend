package com.firdauscollective.backend.controllers.client;

import com.firdauscollective.backend.dtos.common.PagedResponse;
import com.firdauscollective.backend.dtos.common.PaginationRequest;
import com.firdauscollective.backend.dtos.product.FullProductResponse;
import com.firdauscollective.backend.dtos.product.ProductListingClientResponse;
import com.firdauscollective.backend.dtos.product.ProductResponse;
import com.firdauscollective.backend.services.ProductService;
import com.firdauscollective.backend.utils.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/products")
@Tag(name = "Products", description = "Product, variant, color, and asset endpoints")
public class ClientProductController {

    private final ProductService productService;

    public ClientProductController(ProductService productService) {
        this.productService = productService;
    }


    @Operation(
            operationId = "listClientProducts",
            summary = "List published products",
            description = "Returns a paginated list of published products. Search matches product titles."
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
    public ApiResponse<PagedResponse<ProductListingClientResponse>> getClientProducts(
            @ParameterObject @ModelAttribute PaginationRequest paginationRequest) {
        PagedResponse<ProductListingClientResponse> responses = this.productService.getClientProducts(paginationRequest);
        return new ApiResponse<>(HttpStatus.OK, "Fetched!", responses);
    }


    @Operation(
            operationId = "getProductBySlug",
            summary = "Get a product by slug",
            description = "Returns the full product including variants, colors, assets, category, and subcategory. Unpublished products are still returned."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Product fetched successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "Product not found",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class)))
    })
    @GetMapping("/product/{slug}")
    public ApiResponse<FullProductResponse> getProductById(
            @Parameter(name = "slug", description = "Product identifier", example = "1", required = true)
            @PathVariable String slug) {
        FullProductResponse response = this.productService.getFullProductBySlug(slug);
        return new ApiResponse<>(HttpStatus.OK, "Fetched!", response);
    }
}
