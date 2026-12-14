package com.firdauscollective.backend.controllers.client;

import com.firdauscollective.backend.dtos.cart.*;
import com.firdauscollective.backend.services.CartService;
import com.firdauscollective.backend.utils.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@RestController
@RequestMapping("/carts")
@Tag(name = "Carts", description = "Guest and authenticated cart endpoints")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @Operation(
            operationId = "addCartItem",
            summary = "Add an item to the cart",
            description = "Adds a product variant and color to the guest or authenticated user's cart. Guest requests receive a guestId cookie."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Cart item added successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Invalid quantity, stock, or product relationship",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "Product, variant, or color not found",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "409",
                    description = "Product variant and color already exist in the cart",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class)))
    })
    @PostMapping
    public ApiResponse<CartItemResponse> addToCart(@Valid @RequestBody AddToCartRequest request, HttpServletRequest httpServletRequest, HttpServletResponse httpServletResponse) {
        CartItemResponse response = this.cartService.addToCart(request, httpServletRequest, httpServletResponse);
        return new ApiResponse<>(HttpStatus.CREATED, "Added!", response);
    }

    @Operation(
            operationId = "getCart",
            summary = "Get the current cart",
            description = "Returns the guest or authenticated user's cart. A new guest cart and guestId cookie are created when no guest cookie is present."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Cart fetched successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Invalid guest cart",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class)))
    })
    @GetMapping
    public ApiResponse<FullCartResponse> getCartItems(HttpServletRequest httpServletRequest, HttpServletResponse httpServletResponse) {
        FullCartResponse response = this.cartService.getCartItems(httpServletRequest, httpServletResponse);
        return new ApiResponse<>(HttpStatus.OK, "Fetched!", response);
    }

    @Operation(
            operationId = "updateCartItemQuantity",
            summary = "Update a cart item quantity",
            description = "Applies a positive or negative quantity change. A change that reduces the quantity to zero removes the cart item."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Cart item quantity updated"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "204",
                    description = "Cart item removed because its quantity reached zero",
                    content = @Content),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Invalid quantity change, stock, or cart ownership",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "401",
                    description = "Guest cookie is required",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "Cart or cart item not found",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class)))
    })
    @Parameter(name = "cartId", description = "Cart identifier", example = "1", required = true)
    @Parameter(name = "cartItemId", description = "Cart item identifier", example = "1", required = true)
    @PatchMapping("/{cartId}/items/{cartItemId}")
    public ApiResponse<CartItemResponse> updateQuantity(HttpServletRequest httpServletRequest, @PathVariable Long cartId, @PathVariable Long cartItemId, @Valid @RequestBody UpdateCartItemQuantityRequest request) {
        Optional<CartItemResponse> response = this.cartService.updateQuantity(httpServletRequest, cartId, cartItemId, request);
        if(response.isEmpty()) return new ApiResponse<>(HttpStatus.NO_CONTENT, "Removed!", null);
        return new ApiResponse<>(HttpStatus.OK, "Done!", response.get());
    }

    @Operation(
            operationId = "removeCartItem",
            summary = "Remove an item from the cart",
            description = "Removes a cart item owned by the guest or authenticated user."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "204",
                    description = "Cart item removed",
                    content = @Content),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Cart item does not belong to the cart or user",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "401",
                    description = "Guest cookie is required",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "Cart or cart item not found",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class)))
    })
    @Parameter(name = "cartId", description = "Cart identifier", example = "1", required = true)
    @Parameter(name = "cartItemId", description = "Cart item identifier", example = "1", required = true)
    @DeleteMapping("/{cartId}/items/{cartItemId}")
    public ApiResponse<Void> removeCartItem(HttpServletRequest httpServletRequest, @PathVariable Long cartId, @PathVariable Long cartItemId) {
        this.cartService.removeCartItem(httpServletRequest, cartId, cartItemId);
        return new ApiResponse<>("Removed!", HttpStatus.NO_CONTENT);
    }

    @Operation(
            operationId = "mergeGuestCart",
            summary = "Merge the guest cart into the authenticated cart",
            description = "Merges matching guest cart quantities into the authenticated user's cart, copies unmatched items, deletes the guest cart, and clears the guestId cookie."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Carts merged successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "401",
                    description = "Authentication is required",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class)))
    })
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping("/merge")
    public ApiResponse<FullCartResponse> mergeCarts(HttpServletRequest httpServletRequest, HttpServletResponse httpServletResponse) {
        FullCartResponse response = this.cartService.mergeCarts(httpServletRequest, httpServletResponse);
        return new ApiResponse<>(HttpStatus.OK, "Merged!", response);
    }
}
