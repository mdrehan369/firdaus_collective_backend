package com.firdauscollective.backend.controllers.admin;

import com.firdauscollective.backend.dtos.common.PagedResponse;
import com.firdauscollective.backend.dtos.common.PaginationRequest;
import com.firdauscollective.backend.dtos.customer.CustomerMetricsResponse;
import com.firdauscollective.backend.dtos.customer.CustomerResponse;
import com.firdauscollective.backend.services.CustomerService;
import com.firdauscollective.backend.utils.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/customers")
@Tag(name = "Admin - Customers", description = "Customer management and metrics endpoints")
@SecurityRequirement(name = "bearerAuth")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @Operation(
            operationId = "getCustomers",
            summary = "List customers",
            description = "Returns a paginated list of verified customer accounts."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Customers fetched successfully")
    })
    @GetMapping
    public ApiResponse<PagedResponse<CustomerResponse>> getCustomers(@ParameterObject @ModelAttribute PaginationRequest request) {
        PagedResponse<CustomerResponse> response = this.customerService.getCustomers(request);
        return new ApiResponse<>(HttpStatus.OK, "Fetched!", response);
    }

    @Operation(
            operationId = "getCustomerMetrics",
            summary = "Get customer metrics",
            description = "Returns customer and order metrics for the last one month. Revenue includes only successful payments."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Customer metrics fetched successfully")
    })
    @GetMapping("/metrics")
    public ApiResponse<CustomerMetricsResponse> getCustomersMetrics() {
        CustomerMetricsResponse response = this.customerService.getCustomersMetrics();
        return new ApiResponse<>(HttpStatus.OK, "Fetched!", response);
    }

}
