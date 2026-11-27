package com.firdauscollective.backend.mappers;

import com.firdauscollective.backend.dtos.product.ProductVariantResponse;
import com.firdauscollective.backend.models.ProductVariantModel;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ProductVariantMapper {
    ProductVariantResponse toResponse(ProductVariantModel variant);
}
