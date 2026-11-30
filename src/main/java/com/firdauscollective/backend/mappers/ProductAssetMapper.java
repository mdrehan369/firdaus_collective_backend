package com.firdauscollective.backend.mappers;

import com.firdauscollective.backend.dtos.product.ProductAssetResponse;
import com.firdauscollective.backend.models.ProductAssetModel;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ProductAssetMapper {
    ProductAssetResponse toResponse(ProductAssetModel pa);
}
