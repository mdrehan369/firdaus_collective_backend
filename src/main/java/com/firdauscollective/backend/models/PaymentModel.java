package com.firdauscollective.backend.models;

import com.firdauscollective.backend.utils.enums.Currency;
import com.firdauscollective.backend.utils.enums.PaymentProvider;
import com.firdauscollective.backend.utils.enums.PaymentStatus;
import jakarta.persistence.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "payments")
public class PaymentModel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Valid
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private OrderModel order;

    @Enumerated(EnumType.STRING)
    private PaymentProvider provider;

    @NotBlank
    private String providerOrderId;

    private String providerPaymentId;

    @Enumerated(EnumType.STRING)
    private PaymentStatus status;

    @NotNull
    @Positive
    private Integer amount;

    @Enumerated(EnumType.STRING)
    private Currency currency;

    @CreationTimestamp
    @Column(nullable = false, name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false, name = "updated_at")
    private LocalDateTime updatedAt;
}