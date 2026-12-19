package com.firdauscollective.backend.repositories;

import com.firdauscollective.backend.models.PaymentModel;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PaymentRepository extends JpaRepository<PaymentModel, Long> {

    @EntityGraph(attributePaths = { "order", "order.orderItems" })
    Optional<PaymentModel> findByProviderOrderId(String providerOrderId);

    @EntityGraph(attributePaths = { "order", "order.orderItems" })
    Optional<PaymentModel> findByProviderPaymentId(String providerPaymentId);
}
