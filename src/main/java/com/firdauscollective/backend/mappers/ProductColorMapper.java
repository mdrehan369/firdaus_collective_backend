package com.firdauscollective.backend.mappers;

import com.firdauscollective.backend.dtos.product.ProductColorResponse;
import com.firdauscollective.backend.models.ProductColorModel;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ProductColorMapper {
    ProductColorResponse toResponse(ProductColorModel color);
}
