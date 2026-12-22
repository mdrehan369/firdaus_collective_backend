package com.firdauscollective.backend.models;

import com.firdauscollective.backend.utils.enums.Currency;
import com.firdauscollective.backend.utils.enums.OrderStatus;
import com.firdauscollective.backend.utils.enums.PaymentStatus;
import jakarta.persistence.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "orders", indexes = {
        @Index(name = "idx_order_number", columnList = "orderNumber", unique = true)
})
public class OrderModel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Valid
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false)
    private AccountModel account;

    @Valid
    @OneToMany(fetch = FetchType.LAZY, mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItemModel> orderItems = new ArrayList<>();

    private String orderNumber;

    @Enumerated(EnumType.STRING)
    private OrderStatus status;

    @Enumerated(EnumType.STRING)
    private PaymentStatus paymentStatus;

    @NotNull
    @PositiveOrZero
    private Integer subtotal;

    @PositiveOrZero
    private Integer discount;

    @PositiveOrZero
    private Integer shippingCharge;

    @NotNull
    @PositiveOrZero
    private Integer totalAmount;

    @Valid
    @OneToMany(fetch = FetchType.LAZY, mappedBy = "order", cascade = CascadeType.ALL)
    private Set<PaymentModel> payments = new HashSet<>();

    @Enumerated(EnumType.STRING)
    private Currency currency = Currency.INR;

    // Shipping address snapshot
    @NotNull
    @Size(max = 100)
    private String shippingName;

    @NotNull
    @Size(max = 20)
    private String shippingPhone;

    @NotNull
    @Size(max = 200)
    private String shippingAddress;

    @NotNull
    @Size(max = 30)
    private String shippingCity;

    @NotNull
    @Size(max = 30)
    private String shippingState;

    @NotNull
    @Size(max = 10)
    private String shippingPostalCode;

    @NotNull
    @Size(max = 20)
    private String shippingCountry = "INDIA";

    @CreationTimestamp
    @Column(nullable = false, name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false, name = "updated_at")
    private LocalDateTime updatedAt;
}