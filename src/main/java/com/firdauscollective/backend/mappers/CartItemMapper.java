package com.firdauscollective.backend.mappers;

import com.firdauscollective.backend.dtos.cart.CartItemResponse;
import com.firdauscollective.backend.dtos.cart.FullCartItemResponse;
import com.firdauscollective.backend.models.CartItemModel;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface CartItemMapper {
    @Mapping(source = "product.id", target = "productId")
    @Mapping(source = "variant.id", target = "variantId")
    @Mapping(source = "color.id", target = "colorId")
    CartItemResponse toResponse(CartItemModel cartItem);
    FullCartItemResponse toFullResponse(CartItemModel cartItem);
}
