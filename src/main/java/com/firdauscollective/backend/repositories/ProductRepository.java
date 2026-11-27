package com.firdauscollective.backend.repositories;

import com.firdauscollective.backend.dtos.product.ProductListingResponse;
import com.firdauscollective.backend.models.ProductModel;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<ProductModel, Long> {
    Boolean existsByTitle(String title);

    @Query(
            value = """
        SELECT new com.firdauscollective.backend.dtos.product.ProductListingResponse(
            p.id,
            p.title,
            p.slug,
            p.minPrice,

            (SELECT COUNT(v.id)
             FROM ProductVariantModel v
             WHERE v.product = p),

            (SELECT COUNT(c.id)
             FROM ProductColorModel c
             WHERE c.product = p),

            (
                SELECT a.url
                FROM ProductAssetModel pa
                JOIN pa.asset a
                WHERE pa.product = p
                  AND a.assetType = com.firdauscollective.backend.utils.enums.AssetType.IMAGE
                  AND pa.isPrimary = true
            )
        )
        FROM ProductModel p
        WHERE p.isPublished = true
          AND (
                :search IS NULL
             OR :search = ''
             OR LOWER(p.title) LIKE CONCAT('%', CONCAT(LOWER(:search), '%'))
          )
        """,
            countQuery = """
        SELECT COUNT(p)
        FROM ProductModel p
        WHERE p.isPublished = true
          AND (
                :search IS NULL
             OR :search = ''
             OR LOWER(p.title) LIKE CONCAT('%', CONCAT(LOWER(:search), '%'))
          )
        """
    )
    Page<ProductListingResponse> findProductListing(
            @Param("search") String search,
            Pageable pageable
    );
}
