package com.firdauscollective.backend.repositories;

import com.firdauscollective.backend.models.ProductVariantModel;
import com.firdauscollective.backend.utils.enums.ProductSizeUnit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface ProductVariantRepository extends JpaRepository<ProductVariantModel, Long> {
    boolean existsByProductIdAndUnitAndSizeAndIdNot(Long productId, ProductSizeUnit unit, Float size, Long id);

    @Transactional
    @Modifying(flushAutomatically = true)
    @Query("""
            update ProductVariantModel variant
            set variant.reservedStock = variant.reservedStock + :quantity
            where variant.id = :variantId
              and :quantity > 0
              and (variant.stock - variant.reservedStock) >= :quantity
            """)
    int reserveStock(@Param("variantId") Long variantId, @Param("quantity") Integer quantity);

    @Transactional
    @Modifying(flushAutomatically = true)
    @Query("""
            update ProductVariantModel variant
            set variant.stock = variant.stock - :quantity,
                variant.reservedStock = variant.reservedStock - :quantity
            where variant.id = :variantId
              and :quantity > 0
              and variant.reservedStock >= :quantity
              and variant.stock >= :quantity
            """)
    int commitStock(@Param("variantId") Long variantId, @Param("quantity") Integer quantity);

    @Transactional
    @Modifying(flushAutomatically = true)
    @Query("""
            update ProductVariantModel variant
            set variant.reservedStock = variant.reservedStock - :quantity
            where variant.id = :variantId
              and :quantity > 0
              and variant.reservedStock >= :quantity
            """)
    int releaseStock(@Param("variantId") Long variantId, @Param("quantity") Integer quantity);
}
