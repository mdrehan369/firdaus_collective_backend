package com.firdauscollective.backend.controllers.client;

import com.firdauscollective.backend.dtos.address.AddressSummary;
import com.firdauscollective.backend.dtos.address.CreateAddressRequest;
import com.firdauscollective.backend.dtos.address.UpdateAddressRequest;
import com.firdauscollective.backend.services.AddressService;
import com.firdauscollective.backend.utils.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/checkout/addresses")
@Tag(name = "Addresses", description = "Authenticated customer checkout address endpoints")
@SecurityRequirement(name = "bearerAuth")
public class AddressController {
    private final AddressService addressService;

    public AddressController(AddressService addressService) {
        this.addressService = addressService;
    }

    @Operation(
            operationId = "getAddresses",
            summary = "Get current user's addresses",
            description = "Returns all checkout addresses belonging to the authenticated account."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Addresses fetched successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "401",
                    description = "Missing or invalid access token",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class)))
    })
    @GetMapping
    public ApiResponse<List<AddressSummary>> getAllAddresses() {
        List<AddressSummary> responses = this.addressService.getAllAddresses();
        return new ApiResponse<>(HttpStatus.OK, "Fetched!", responses);
    }

    @Operation(
            operationId = "createAddress",
            summary = "Create an address",
            description = "Creates a checkout address for the authenticated account."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Address created successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Invalid address request",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "401",
                    description = "Missing or invalid access token",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class)))
    })
    @PostMapping
    public ApiResponse<AddressSummary> createAddress(@Valid @RequestBody CreateAddressRequest request) {
        AddressSummary response = this.addressService.createAddress(request);
        return new ApiResponse<>(HttpStatus.CREATED, "Created!", response);
    }

    @Operation(
            operationId = "updateAddress",
            summary = "Update an address",
            description = "Updates an owned checkout address. Only provided fields are changed."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Address updated successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Invalid address request",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "401",
                    description = "Missing or invalid access token",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "Address not found",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class)))
    })
    @PatchMapping("/{addressId}")
    public ApiResponse<AddressSummary> updateAddress(
            @Parameter(description = "Address identifier", example = "1", required = true)
            @PathVariable Long addressId,
            @Valid @RequestBody UpdateAddressRequest request) {
        AddressSummary response = this.addressService.updateAddress(addressId, request);
        return new ApiResponse<>(HttpStatus.OK, "Updated!", response);
    }

    @Operation(
            operationId = "deleteAddress",
            summary = "Delete an address",
            description = "Deletes an owned checkout address."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "204", description = "Address deleted successfully", content = @Content),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "401",
                    description = "Missing or invalid access token",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "Address not found",
                    content = @Content(schema = @Schema(implementation = ApiResponse.Payload.class)))
    })
    @DeleteMapping("/{addressId}")
    public ApiResponse<Void> deleteAddress(
            @Parameter(description = "Address identifier", example = "1", required = true)
            @PathVariable Long addressId) {
        this.addressService.removeAddress(addressId);
        return new ApiResponse<>(HttpStatus.NO_CONTENT, "Deleted!", null);
    }

}
