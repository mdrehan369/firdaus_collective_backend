package com.firdauscollective.backend.controllers.admin;

import com.firdauscollective.backend.dtos.common.PagedResponse;
import com.firdauscollective.backend.dtos.common.PaginationRequest;
import com.firdauscollective.backend.dtos.order.OrderResponse;
import com.firdauscollective.backend.dtos.order.OrderSummary;
import com.firdauscollective.backend.dtos.order.UpdateOrderStatusRequest;
import com.firdauscollective.backend.services.OrderService;
import com.firdauscollective.backend.utils.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/orders")
@Tag(name = "Admin - Orders", description = "Order management endpoints")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @Operation(
            operationId = "getOrdersListing",
            summary = "List orders",
            description = "Returns a paginated list of orders ordered by creation time."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Orders fetched successfully")
    })
    @GetMapping
    public ApiResponse<PagedResponse<OrderSummary>> getOrdersListing(@ParameterObject @ModelAttribute PaginationRequest request) {
        PagedResponse<OrderSummary> response = this.orderService.getOrdersListing(request);
        return new ApiResponse<>(HttpStatus.OK, "Fetched!", response);
    }

    @Operation(
            operationId = "getOrderByOrderNumber",
            summary = "Get order details",
            description = "Returns the full details of an order identified by its order number."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Order fetched successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "Order not found",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class)))
    })
    @GetMapping("/order/{orderNumber}")
    public ApiResponse<OrderResponse> getOrdersListing(
            @Parameter(name = "orderNumber", description = "Order number", example = "ORD-12345678", required = true)
            @PathVariable String orderNumber) {
        OrderResponse response = this.orderService.getOrderByOrderNumber(orderNumber);
        return new ApiResponse<>(HttpStatus.OK, "Fetched!", response);
    }

    @Operation(
            operationId = "updateOrderStatus",
            summary = "Update order status",
            description = """
                    Moves an order to the next valid lifecycle stage.
                    Allowed transitions: PENDING -> CONFIRMED|CANCELLED, CONFIRMED -> PROCESSING|CANCELLED,
                    PROCESSING -> SHIPPED|CANCELLED, SHIPPED -> DELIVERED. DELIVERED and CANCELLED are terminal.
                    PENDING -> CONFIRMED requires a successful payment; PENDING -> CANCELLED releases reserved stock.
                    CONFIRMED/PROCESSING -> CANCELLED only changes order status (no automatic refund or stock restock).
                    """
    )
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Order status updated"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Invalid request body or invalid status transition",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "Order not found",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "422",
                    description = "Reserved stock could not be released",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class)))
    })
    @PatchMapping("/order/{orderNumber}/status")
    public ApiResponse<OrderResponse> updateOrderStatus(
            @Parameter(name = "orderNumber", description = "Order number", example = "ORD-12345678", required = true)
            @PathVariable String orderNumber,
            @Valid @RequestBody UpdateOrderStatusRequest request) {
        OrderResponse response = this.orderService.updateOrderStatus(orderNumber, request);
        return new ApiResponse<>(HttpStatus.OK, "Updated!", response);
    }
}
