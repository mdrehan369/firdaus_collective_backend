package com.firdauscollective.backend.repositories;

import com.firdauscollective.backend.models.OrderItemModel;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderItemRepository extends JpaRepository<OrderItemModel, Long> {
}
