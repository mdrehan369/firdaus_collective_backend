package com.firdauscollective.backend.dtos.product;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotEmpty;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public record AddProductAssetRequest(
        @Schema(description = "Uploaded asset identifiers to attach to the product", example = "[10, 11]")
        @NotEmpty(message = "Asset identifiers are required")
        List<Long> assetIds
) {
    @JsonIgnore
    @AssertTrue(message = "Duplicate product assets not allowed!")
    public boolean isProductAssetIdsUnique() {
        if(assetIds == null || assetIds.isEmpty())
            return true;
        Set<Long> uniqueProductAssetIds = new HashSet<>(assetIds);
        return uniqueProductAssetIds.size() == assetIds.size();
    }
}
