package com.firdauscollective.backend.models;

import com.firdauscollective.backend.utils.enums.ProductSizeUnit;
import jakarta.persistence.*;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Getter
@NoArgsConstructor
@Entity
@Table(name = "product_variants")
@Check(constraints = "stock >= 0 and reserved_stock >= 0 and reserved_stock <= stock")
public class ProductVariantModel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Setter
    @NotNull(message = "Stock is required")
    @PositiveOrZero(message = "Stock cannot be negative")
    @Column(nullable = false)
    private Integer stock = 0;

    @NotNull(message = "Reserved stock is required")
    @PositiveOrZero(message = "Reserved stock cannot be negative")
    @ColumnDefault("0")
    @Column(nullable = false, name = "reserved_stock")
    private Integer reservedStock = 0;

    @Setter
    @Positive(message = "Size must be greater than zero")
    private Float size;

    @Setter
    @NotNull(message = "Price is required")
    @Positive(message = "Price must be greater than zero")
    @Column(nullable = false)
    private Integer price;

    @Setter
    @Positive(message = "Compare price must be greater than zero")
    private Integer comparePrice;
    // grams
    @Setter
    @Positive(message = "Weight must be greater than zero")
    private Integer weight;

    @Setter
    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private ProductSizeUnit unit;

    @Setter
    @NotNull(message = "Product is required")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private ProductModel product;

    @CreationTimestamp
    @Column(nullable = false, name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false, name = "updated_at")
    private LocalDateTime updatedAt;

    @AssertTrue(message = "Compare price must be greater than or equal to price")
    public boolean isComparePriceValid() {
        return comparePrice == null || price == null || comparePrice >= price;
    }

    @AssertTrue(message = "Size and unit must be provided together")
    public boolean isSizeUnitValid() {
        return (size == null && unit == null) || (size != null && unit != null);
    }

    public ProductVariantModel(ProductSizeUnit unit, Integer weight, Integer comparePrice, Integer price, Float size, Integer stock) {
        this.unit = unit;
        this.weight = weight;
        this.comparePrice = comparePrice;
        this.price = price;
        this.size = size;
        this.stock = stock;
    }

    public void setReservedStock(Integer reservedStock) {
        this.reservedStock = reservedStock;
    }
}
