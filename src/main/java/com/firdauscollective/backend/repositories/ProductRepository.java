package com.firdauscollective.backend.repositories;

import com.firdauscollective.backend.dtos.product.ProductListingResponse;
import com.firdauscollective.backend.models.ProductAssetModel;
import com.firdauscollective.backend.models.ProductColorModel;
import com.firdauscollective.backend.models.ProductModel;
import com.firdauscollective.backend.models.ProductVariantModel;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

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

    @EntityGraph(attributePaths = {"category", "subCategory"})
    Page<ProductModel> findByTitleContainsAndIsPublishedTrue(String title, Pageable pageable);

    @EntityGraph(attributePaths = {"category", "subCategory"})
    Page<ProductModel> findByIdInAndTitleContainsAndIsPublishedTrue(Collection<Long> productIds, String title, Pageable pageable);

    @Query("""
        SELECT v
        FROM ProductVariantModel v
        JOIN FETCH v.product p
        WHERE p.id IN :productIds
        """)
    List<ProductVariantModel> findVariantsByProductIds(@Param("productIds") Collection<Long> productIds);

    @Query("""
        SELECT c
        FROM ProductColorModel c
        JOIN FETCH c.product p
        WHERE p.id IN :productIds
        """)
    List<ProductColorModel> findColorsByProductIds(@Param("productIds") Collection<Long> productIds);

    @Query("""
        SELECT pa
        FROM ProductAssetModel pa
        JOIN FETCH pa.product p
        JOIN FETCH pa.asset a
        WHERE p.id IN :productIds
          AND pa.isPrimary = true
        """)
    List<ProductAssetModel> findPrimaryAssetsByProductIds(@Param("productIds") Collection<Long> productIds);

    Optional<ProductModel> findBySlugAndIsPublishedTrue(String slug);

    boolean existsByCategory_Id(int id);

    boolean existsBySubCategory_Id(int id);
}
