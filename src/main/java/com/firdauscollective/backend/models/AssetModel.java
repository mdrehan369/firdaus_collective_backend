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

enum AssetType {
    IMAGE,
    VIDEO
}

@Getter
@NoArgsConstructor
@Entity
@Table(
        name = "assets",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_assets_file_id",
                columnNames = "file_id"
        )
)
public class AssetModel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Asset URL is required")
    @Size(max = 2048, message = "Asset URL must be at most 2048 characters")
    @Column(length = 2048, nullable = false)
    private String url;

    @NotBlank(message = "File ID is required")
    @Size(max = 255, message = "File ID must be at most 255 characters")
    @Column(length = 255, nullable = false)
    private String fileId;

    @Size(max = 255, message = "Alt text must be at most 255 characters")
    @Column(length = 255)
    private String altText;

    @NotNull(message = "Asset type is required")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AssetType assetType;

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

    public void setUrl(String url) {
        this.url = url;
    }

    public void setFileId(String fileId) {
        this.fileId = fileId;
    }

    public void setAltText(String altText) {
        this.altText = altText;
    }

    public void setAssetType(AssetType assetType) {
        this.assetType = assetType;
    }

    public void setProduct(ProductModel product) {
        this.product = product;
    }
}
