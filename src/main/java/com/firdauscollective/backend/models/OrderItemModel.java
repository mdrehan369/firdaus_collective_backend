package com.firdauscollective.backend.models;

import jakarta.persistence.*;
import jakarta.validation.Valid;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Setter
@Getter
@NoArgsConstructor
@Entity
@Table(name = "order_items")
public class OrderItemModel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Valid
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(nullable = false, name = "order_id")
    private OrderModel order;

    private Long productId;
    private Long variantId;
    private Long colorId;

    private String productName;
    private String variantName;
    private String colorName;

    private String imageUrl;

    private BigDecimal unitPrice;
    private Integer quantity;
    private BigDecimal totalPrice;
}