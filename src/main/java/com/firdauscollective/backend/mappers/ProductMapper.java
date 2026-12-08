package com.firdauscollective.backend.mappers;

import com.firdauscollective.backend.dtos.product.FullProductResponse;
import com.firdauscollective.backend.dtos.product.ProductResponse;
import com.firdauscollective.backend.dtos.product.ProductSummary;
import com.firdauscollective.backend.models.ProductModel;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ProductMapper {
    @Mapping(target = "subCategory", source = "subCategory")
    ProductResponse toResponse(ProductModel product);
    @Mapping(target = "subCategory", source = "subCategory")
    ProductSummary toProductSummary(ProductModel product);

    FullProductResponse toFullProduct(ProductModel product);
}
