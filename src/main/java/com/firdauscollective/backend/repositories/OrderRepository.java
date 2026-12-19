package com.firdauscollective.backend.repositories;

import com.firdauscollective.backend.models.OrderModel;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<OrderModel, Long> {

}
