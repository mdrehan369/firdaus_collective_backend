package com.firdauscollective.backend.repositories;

import com.firdauscollective.backend.dtos.order.OrderSummary;
import com.firdauscollective.backend.models.OrderModel;
import com.firdauscollective.backend.utils.enums.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<OrderModel, Long> {
    @Query(
            value = """
            SELECT new com.firdauscollective.backend.dtos.order.OrderSummary(
                o.id,
                o.orderNumber,
                o.shippingPhone,
                o.status,
                o.paymentStatus,
                CAST(COUNT(i.id) AS integer),
                o.totalAmount,
                o.currency,
                o.createdAt
            )
            FROM OrderModel o
            LEFT JOIN o.orderItems i
            GROUP BY
                o.id,
                o.orderNumber,
                o.shippingPhone,
                o.status,
                o.paymentStatus,
                o.totalAmount,
                o.currency,
                o.createdAt
            """,
            countQuery = "SELECT COUNT(o) FROM OrderModel o"
    )
    Page<OrderSummary> findOrderSummaries(Pageable pageable);

    @EntityGraph(attributePaths = {"account", "orderItems", "payments"})
    Optional<OrderModel> findByOrderNumber(String orderNumber);

    long countByStatusNotInAndCreatedAtGreaterThanEqual(Collection<OrderStatus> statuses, LocalDateTime createdAt);
}
