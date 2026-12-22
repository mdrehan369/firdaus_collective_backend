package com.firdauscollective.backend.mappers;

import com.firdauscollective.backend.dtos.order.OrderResponse;
import com.firdauscollective.backend.models.OrderModel;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface OrderMapper {
    OrderResponse toResponse(OrderModel order);
}
