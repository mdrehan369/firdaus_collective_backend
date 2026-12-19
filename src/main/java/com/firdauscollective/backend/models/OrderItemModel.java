package com.firdauscollective.backend.models;

import com.firdauscollective.backend.utils.enums.ProductSizeUnit;
import jakarta.persistence.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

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

    @Valid
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private ProductModel product;

    @Valid
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "variant_id", nullable = false)
    private ProductVariantModel variant;

    @Valid
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "color_id", nullable = false)
    private ProductColorModel color;

    @NotBlank(message = "Product title is required")
    @Size(min = 2, max = 100, message = "Title must be between 2 and 100 characters")
    @Column(length = 100, nullable = false)
    private String productTitle;

    @Positive(message = "Size must be greater than zero")
    private Float variantSize;

    @NotNull(message = "Price is required")
    @Positive(message = "Price must be greater than zero")
    @Column(nullable = false)
    private Integer variantPrice;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private ProductSizeUnit variantSizeUnit;

    @NotBlank(message = "Color is required")
    @Size(max = 16, message = "Color must be at most 16 characters")
    @Column(length = 16, nullable = false)
    private String productColor;

    @NotBlank(message = "Color label is required")
    @Size(max = 100, message = "Color label must be at most 100 characters")
    @Column(length = 100, nullable = false)
    private String productLabel;

    @NotNull
    @Positive
    private Integer quantity;
}