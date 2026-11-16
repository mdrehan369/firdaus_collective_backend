package com.firdauscollective.backend.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Getter
@NoArgsConstructor
@Entity
@Table(
        name = "sub_categories",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_sub_categories_name_category",
                columnNames = {"name", "category_id"}
        )
)
public class SubCategoryModel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @NotBlank(message = "Subcategory name is required")
    @Size(min = 2, max = 50, message = "Name must be between 2 and 50 characters")
    @Column(
            length = 50,
            nullable = false
    )
    private String name;

    @CreationTimestamp
    @Column(nullable = false, name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false, name = "updated_at")
    private LocalDateTime updatedAt;

    @NotNull(message = "Category is required")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private CategoryModel category;

    public void setName(String name) {
        this.name = name;
    }

    public void setCategory(CategoryModel category) {
        this.category = category;
    }
}
