package com.firdauscollective.backend.repositories;

import com.firdauscollective.backend.models.PaymentModel;
import com.firdauscollective.backend.utils.enums.PaymentStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<PaymentModel, Long> {

    @EntityGraph(attributePaths = { "order", "order.orderItems" })
    Optional<PaymentModel> findByProviderOrderId(String providerOrderId);

    @EntityGraph(attributePaths = { "order", "order.orderItems" })
    Optional<PaymentModel> findByProviderPaymentId(String providerPaymentId);

    @Query("""
            select coalesce(sum(p.amount), 0)
            from PaymentModel p
            where p.status = :status
              and p.createdAt >= :from
            """)
    Long getRevenueSince(@Param("status") PaymentStatus status, @Param("from") LocalDateTime from);
}
