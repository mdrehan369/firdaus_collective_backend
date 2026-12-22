package com.firdauscollective.backend.services;

import com.firdauscollective.backend.core.exceptions.BadRequestException;
import com.firdauscollective.backend.core.exceptions.ResourceNotFoundException;
import com.firdauscollective.backend.core.exceptions.UnprocessableException;
import com.firdauscollective.backend.dtos.common.PagedResponse;
import com.firdauscollective.backend.dtos.common.PaginationRequest;
import com.firdauscollective.backend.dtos.order.OrderResponse;
import com.firdauscollective.backend.dtos.order.OrderSummary;
import com.firdauscollective.backend.dtos.order.UpdateOrderStatusRequest;
import com.firdauscollective.backend.mappers.OrderMapper;
import com.firdauscollective.backend.models.OrderItemModel;
import com.firdauscollective.backend.models.OrderModel;
import com.firdauscollective.backend.repositories.OrderRepository;
import com.firdauscollective.backend.repositories.ProductVariantRepository;
import com.firdauscollective.backend.utils.ApiResponse;
import com.firdauscollective.backend.utils.enums.OrderStatus;
import com.firdauscollective.backend.utils.enums.PaymentStatus;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

@Service
public class OrderService {

    private final OrderRepository orderRepository;

    private final OrderMapper orderMapper;

    private final ProductVariantRepository productVariantRepository;

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("createdAt");
    private static final String DEFAULT_SORT_FIELD = "createdAt";

    private static final Map<OrderStatus, Set<OrderStatus>> ALLOWED_TRANSITIONS = Map.of(
            OrderStatus.PENDING, Set.of(OrderStatus.CONFIRMED, OrderStatus.CANCELLED),
            OrderStatus.CONFIRMED, Set.of(OrderStatus.PROCESSING, OrderStatus.CANCELLED),
            OrderStatus.PROCESSING, Set.of(OrderStatus.SHIPPED, OrderStatus.CANCELLED),
            OrderStatus.SHIPPED, Set.of(OrderStatus.DELIVERED),
            OrderStatus.DELIVERED, Set.of(),
            OrderStatus.CANCELLED, Set.of()
    );

    public OrderService(OrderRepository orderRepository, OrderMapper orderMapper, ProductVariantRepository productVariantRepository) {
        this.orderRepository = orderRepository;
        this.orderMapper = orderMapper;
        this.productVariantRepository = productVariantRepository;
    }

    public PagedResponse<OrderSummary> getOrdersListing(PaginationRequest request) {
        Page<OrderSummary> orders = this.orderRepository.findOrderSummaries(request.toPageable(ALLOWED_SORT_FIELDS, DEFAULT_SORT_FIELD));

        return new PagedResponse<>(
                orders.toList(),
                request.page(),
                request.limit(),
                orders.getTotalElements(),
                orders.getTotalPages(),
                orders.hasNext(),
                orders.hasPrevious()
        );
    }

    public OrderResponse getOrderByOrderNumber(String orderNumber) {
        OrderModel order = this.orderRepository.findByOrderNumber(orderNumber).orElseThrow(
                () -> new ResourceNotFoundException("Order not found!")
        );

        return this.orderMapper.toResponse(order);
    }

    @Transactional
    public OrderResponse updateOrderStatus(String orderNumber, UpdateOrderStatusRequest request) {
        OrderModel order = this.orderRepository.findByOrderNumber(orderNumber).orElseThrow(
                () -> new ResourceNotFoundException("Order not found!")
        );

        OrderStatus currentStatus = order.getStatus();
        OrderStatus nextStatus = request.status();

        if (!ALLOWED_TRANSITIONS.getOrDefault(currentStatus, Set.of()).contains(nextStatus)) {
            throw new BadRequestException("Cannot change order status from " + currentStatus + " to " + nextStatus);
        }

        if (currentStatus == OrderStatus.PENDING && nextStatus == OrderStatus.CONFIRMED
                && order.getPaymentStatus() != PaymentStatus.SUCCESS) {
            throw new BadRequestException("Order payment has not been confirmed");
        }

        if (currentStatus == OrderStatus.PENDING && nextStatus == OrderStatus.CANCELLED) {
            releaseReservedStock(order);
        }

        order.setStatus(nextStatus);
        OrderModel saved = this.orderRepository.save(order);
        return this.orderMapper.toResponse(saved);
    }

    private void releaseReservedStock(OrderModel order) {
        Map<Long, Integer> quantitiesByVariant = new HashMap<>();
        for (OrderItemModel item : order.getOrderItems()) {
            quantitiesByVariant.merge(item.getVariant().getId(), item.getQuantity(), Integer::sum);
        }

        for (Map.Entry<Long, Integer> entry : quantitiesByVariant.entrySet()) {
            int released = this.productVariantRepository.releaseStock(entry.getKey(), entry.getValue());
            if (released == 0) {
                throw new UnprocessableException("Unable to release reserved stock for order");
            }
        }
    }
}
