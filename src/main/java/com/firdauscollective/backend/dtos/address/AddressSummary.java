package com.firdauscollective.backend.dtos.address;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Checkout address summary.")
public record AddressSummary(
        @Schema(description = "Address identifier", example = "1")
        Long id,
        @Schema(description = "Recipient full name", example = "Jane Doe")
        String name,
        @Schema(description = "Recipient phone number", example = "9876543210")
        String phone,
        @Schema(description = "Street address", example = "221B Baker Street")
        String address,
        @Schema(description = "City", example = "Mumbai")
        String city,
        @Schema(description = "State or province", example = "Maharashtra")
        String state,
        @Schema(description = "Postal code", example = "400001")
        String postalCode,
        @Schema(description = "Country", example = "India")
        String country
) {
}
