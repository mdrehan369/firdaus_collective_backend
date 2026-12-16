package com.firdauscollective.backend.dtos.address;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Request payload for creating a checkout address.")
public record CreateAddressRequest(
        @Schema(description = "Recipient full name", example = "Jane Doe")
        @NotBlank(message = "Name is required")
        @Size(max = 100, message = "Name must be at most 100 characters")
        String name,

        @Schema(description = "Recipient phone number", example = "9876543210")
        @NotBlank(message = "Phone is required")
        @Size(max = 20, min = 10, message = "Phone must be between 10 and 20 characters")
        String phone,

        @Schema(description = "Street address", example = "221B Baker Street")
        @NotBlank(message = "Address is required")
        @Size(max = 200, message = "Address must be at most 200 characters")
        String address,

        @Schema(description = "City", example = "Mumbai")
        @NotBlank(message = "City is required")
        @Size(max = 30, message = "City must be at most 30 characters")
        String city,

        @Schema(description = "State or province", example = "Maharashtra")
        @NotBlank(message = "State is required")
        @Size(max = 30, message = "State must be at most 30 characters")
        String state,

        @Schema(description = "Postal code", example = "400001")
        @NotBlank(message = "Postal code is required")
        @Size(max = 10, message = "Postal code must be at most 10 characters")
        String postalCode,

        @Schema(description = "Country", example = "India")
        @NotBlank(message = "Country is required")
        @Size(max = 20, message = "Country must be at most 20 characters")
        String country
) {
        public CreateAddressRequest {
                name = normalizeSpaces(name);
                phone = normalizePhone(phone);
                address = normalizeSpaces(address);
                city = normalizeSpaces(city);
                state = normalizeSpaces(state);
                postalCode = normalizeCode(postalCode);
                country = normalizeSpaces(country);
        }

        private static String normalizeSpaces(String input) {
                return input == null ? null : input.trim().replaceAll("\\s+", " ");
        }

        private static String normalizePhone(String input) {
                return input == null ? null : input.trim().replaceAll("[\\s\\-()]", "");
        }

        private static String normalizeCode(String input) {
                return input == null ? null : input.trim().replaceAll("\\s+", " ").toUpperCase();
        }
}
