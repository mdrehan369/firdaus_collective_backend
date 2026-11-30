package com.firdauscollective.backend.dtos.product;

import com.firdauscollective.backend.dtos.asset.AssetResponse;
import io.swagger.v3.oas.annotations.media.Schema;

public record ProductAssetResponse(
        @Schema(description = "Product asset identifier", example = "1")
        Long id,

        @Schema(description = "Uploaded asset details")
        AssetResponse asset
) {}
