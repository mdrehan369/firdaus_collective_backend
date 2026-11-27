package com.firdauscollective.backend.dtos.product;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.firdauscollective.backend.utils.enums.ProductSizeUnit;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public record CreateProductRequest(
        @Schema(description = "Product title", example = "Arabica Coffee Beans")
        @NotBlank
        @Size(min = 2, max = 100, message = "Title of the product should be in between 2 and 100 letters!")
        String title,

        @Schema(description = "Product description", example = "Freshly roasted arabica beans")
        @NotBlank
        String details,

        @Schema(description = "Category identifier", example = "1")
        @NotNull
        @Positive(message = "Invalid category!")
        Integer categoryId,

        @Schema(description = "Subcategory identifier", example = "2")
        @NotNull
        @Positive(message = "Invalid sub category!")
        Integer subCategoryId,

        @Schema(description = "Product variants; size and unit pairs must be unique")
        @NotEmpty
        List<@Valid CreateProductVariantRequest> variants,

        @Schema(description = "Product colors; color and label values must be unique")
        @NotEmpty
        List<@Valid CreateProductColorRequest> colors,

        @Schema(description = "Uploaded asset identifiers to attach to the product", example = "[10, 11]")
        @NotEmpty
        List<Long> assetIds,

        @Schema(description = "Asset identifier used as the primary product image", example = "10")
        @NotNull
        @Positive(message = "Invalid primary asset id!")
        Long primaryAssetId
) {
        private record VariantKey(Float size, ProductSizeUnit unit) {}

        @JsonIgnore
        @AssertTrue(message = "Duplicate variants with the same size and unit are not allowed!")
        public boolean isVariantsUnique() {
                if (variants == null || variants.isEmpty()) {
                        return true;
                }

                Set<VariantKey> seen = new HashSet<>();
                for (CreateProductVariantRequest v : variants) {
                        if (v == null || v.size() == null || v.unit() == null) {
                                continue;
                        }
                        if (!seen.add(new VariantKey(v.size(), v.unit()))) {
                                return false;
                        }
                }

                return true;
        }

        @JsonIgnore
        @AssertTrue(message = "Duplicate colors or labels are not allowed!")
        public boolean isColorsUnique() {
                if (colors == null || colors.isEmpty()) {
                        return true;
                }

                Set<String> seenColor = new HashSet<>();
                Set<String> seenLabel = new HashSet<>();
                for (CreateProductColorRequest c : colors) {
                        if (c == null || c.color() == null || c.label() == null) {
                                continue;
                        }
                        if (!seenColor.add(c.color()) || !seenLabel.add(c.label())) {
                                return false;
                        }
                }
                return true;
        }

        @JsonIgnore
        @AssertTrue(message = "Duplicate product assets not allowed!")
        public boolean isProductAssetIdsUnique() {
                if(assetIds == null || assetIds.isEmpty())
                        return true;
                Set<Long> uniqueProductAssetIds = new HashSet<>(assetIds);
            return uniqueProductAssetIds.size() == assetIds.size();
        }

        @JsonIgnore
        @AssertTrue(message = "Primary asset not found in the list!")
        public boolean isPrimaryAssetIncluded() {
                return assetIds == null || assetIds.contains(primaryAssetId);
        }
}
