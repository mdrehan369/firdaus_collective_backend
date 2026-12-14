package com.firdauscollective.backend.repositories;

import com.firdauscollective.backend.models.CartItemModel;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CartItemRepository extends JpaRepository<CartItemModel, Long> {
    boolean existsByProduct_IdAndVariant_IdAndColor_IdAndCart_Id(Long productId, Long variantId, Long colorId, Long cartId);

    @EntityGraph(attributePaths = { "variant", "color", "product", "product.category", "product.subCategory" })
    List<CartItemModel> findByCart_Id(Long cartId);

    @Modifying(flushAutomatically = true)
    @Query("delete from CartItemModel cartItem where cartItem.cart.id = :cartId")
    int deleteByCartId(@Param("cartId") Long cartId);
}
