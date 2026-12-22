package com.firdauscollective.backend.dtos.order;
import com.firdauscollective.backend.utils.enums.ProductSizeUnit;

public record OrderItemResponse(
        Long id,

        String productTitle,

        Float variantSize,

        Integer variantPrice,

        ProductSizeUnit variantSizeUnit,

        String productColor,

        String productLabel,

        Integer quantity
) {
}
