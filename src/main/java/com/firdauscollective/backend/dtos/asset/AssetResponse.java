package com.firdauscollective.backend.dtos.asset;

import com.firdauscollective.backend.utils.enums.AssetType;
import io.swagger.v3.oas.annotations.media.Schema;

public record AssetResponse(
        @Schema(description = "Asset identifier", example = "1")
        Long id,

        @Schema(description = "Public asset URL", example = "https://ik.imagekit.io/example/coffee.jpg")
        String url,

        @Schema(description = "ImageKit file identifier", example = "coffee.jpg")
        String fileId,

        @Schema(description = "Asset type", example = "IMAGE")
        AssetType assetType
) {}
