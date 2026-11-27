package com.firdauscollective.backend.models;

import com.firdauscollective.backend.utils.enums.AssetType;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.aspectj.bridge.IMessage;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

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

    @Setter
    @NotBlank(message = "Asset URL is required")
    @Size(max = 2048, message = "Asset URL must be at most 2048 characters")
    @Column(length = 2048, nullable = false)
    private String url;

    @Setter
    @NotBlank(message = "File ID is required")
    @Size(max = 255, message = "File ID must be at most 255 characters")
    @Column(length = 255, nullable = false, name = "file_id")
    private String fileId;

    @Setter
    @NotNull(message = "Asset type is required")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, name = "asset_type")
    private AssetType assetType;

    @Setter
    @NotNull
    @Column(name = "is_assigned")
    private Boolean isAssigned = false;

    @CreationTimestamp
    @Column(nullable = false, name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false, name = "updated_at")
    private LocalDateTime updatedAt;

}
