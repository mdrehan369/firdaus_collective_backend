package com.firdauscollective.backend.mappers;

import com.firdauscollective.backend.dtos.asset.AssetResponse;
import com.firdauscollective.backend.models.AssetModel;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface AssetMapper {
    AssetResponse toResponse(AssetModel assetModel);
}