package com.firdauscollective.backend.models;

import jakarta.persistence.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@NoArgsConstructor
@Entity
@Table(name = "products")
@Check(constraints = "min_price > 0")
public class ProductModel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Setter
    @NotBlank(message = "Product title is required")
    @Size(min = 2, max = 100, message = "Title must be between 2 and 100 characters")
    @Column(length = 100, nullable = false, unique = true)
    private String title;

    @Setter
    @NotBlank(message = "Product slug is required")
    @Size(max = 20, message = "Slug must be at most 20 characters")
    @Pattern(
            regexp = "^[a-z0-9]+(?:-[a-z0-9]+)*$",
            message = "Slug must contain only lowercase letters, numbers and hyphens"
    )
    @Column(length = 20, nullable = false, unique = true)
    private String slug;

    @Setter
    @NotNull(message = "Published flag is required")
    @ColumnDefault("true")
    @Column(nullable = false, name = "is_published")
    private Boolean isPublished = true;

    @Setter
    @Size(max = 2000, message = "Details must be at most 2000 characters")
    @NotBlank(message = "Product details are required")
    @Column(columnDefinition = "TEXT", nullable = false, length = 2000)
    private String details;

    // paise
    @Setter
    @NotNull(message = "Minimum price is required")
    @Positive(message = "Minimum price must be greater than zero")
    @Column(nullable = false, name = "min_price")
    private Integer minPrice;

    @Setter
    @NotNull(message = "Category is required")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private CategoryModel category;

    @Setter
    @NotNull(message = "Subcategory is required")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subcategory_id", nullable = false)
    private SubCategoryModel subCategory;

    @Setter
    @Valid
    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ProductVariantModel> productVariants = new ArrayList<>();

    @Setter
    @Valid
    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ProductColorModel> productColors = new ArrayList<>();

    @Setter
    @Valid
    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ProductAssetModel> productAssets = new ArrayList<>();

    @CreationTimestamp
    @Column(nullable = false, name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false, name = "updated_at")
    private LocalDateTime updatedAt;


    public void addVariant(ProductVariantModel pv) {
        this.productVariants.add(pv);
        pv.setProduct(this);
    }

    public void addColor(ProductColorModel pc) {
        this.productColors.add(pc);
        pc.setProduct(this);
    }

    public void addProductAsset(ProductAssetModel pa) {
        this.productAssets.add(pa);
        pa.setProduct(this);
    }

}
