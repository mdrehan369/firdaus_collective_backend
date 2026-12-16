package com.firdauscollective.backend.models;

import com.firdauscollective.backend.utils.enums.PaymentStatus;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "payments")
public class PaymentModel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    private OrderModel order;

    private String provider;

    private String providerOrderId;

    private String providerPaymentId;

    @Enumerated(EnumType.STRING)
    private PaymentStatus status;

    private BigDecimal amount;

    private String currency;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}