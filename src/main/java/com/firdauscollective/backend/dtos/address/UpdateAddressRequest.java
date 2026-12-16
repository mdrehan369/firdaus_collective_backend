package com.firdauscollective.backend.dtos.address;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Request payload for partially updating a checkout address. Only provided fields are changed.")
public record UpdateAddressRequest(
        @Schema(description = "Recipient full name", example = "Jane Doe")
        @Size(max = 100, message = "Name must be at most 100 characters")
        @Pattern(regexp = ".*\\S.*", message = "Name must not be blank")
        String name,

        @Schema(description = "Recipient phone number", example = "9876543210")
        @Size(max = 20, min = 10, message = "Phone must be between 10 and 20 characters")
        String phone,

        @Schema(description = "Street address", example = "221B Baker Street")
        @Size(max = 200, message = "Address must be at most 200 characters")
        @Pattern(regexp = ".*\\S.*", message = "Address must not be blank")
        String address,

        @Schema(description = "City", example = "Mumbai")
        @Size(max = 30, message = "City must be at most 30 characters")
        @Pattern(regexp = ".*\\S.*", message = "City must not be blank")
        String city,

        @Schema(description = "State or province", example = "Maharashtra")
        @Size(max = 30, message = "State must be at most 30 characters")
        @Pattern(regexp = ".*\\S.*", message = "State must not be blank")
        String state,

        @Schema(description = "Postal code", example = "400001")
        @Size(max = 10, message = "Postal code must be at most 10 characters")
        @Pattern(regexp = ".*\\S.*", message = "Postal code must not be blank")
        String postalCode,

        @Schema(description = "Country", example = "India")
        @Size(max = 20, message = "Country must be at most 20 characters")
        @Pattern(regexp = ".*\\S.*", message = "Country must not be blank")
        String country
) {
        public UpdateAddressRequest {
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
