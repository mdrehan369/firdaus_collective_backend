package com.firdauscollective.backend.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Getter
@NoArgsConstructor
@Entity
@Table(
        name = "product_colors",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_product_colors_product_color",
                columnNames = {"product_id", "color"}
        )
)
public class ProductColorModel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // TODO: Add regex for proper color coding
    @Setter
    @NotBlank(message = "Color is required")
    @Size(max = 16, message = "Color must be at most 16 characters")
    @Column(length = 16, nullable = false)
    private String color;

    @Setter
    @NotBlank(message = "Color label is required")
    @Size(max = 100, message = "Color label must be at most 100 characters")
    @Column(length = 100, nullable = false)
    private String label;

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

    public ProductColorModel(String color, String label) {
        this.color = color;
        this.label = label;
    }
}
