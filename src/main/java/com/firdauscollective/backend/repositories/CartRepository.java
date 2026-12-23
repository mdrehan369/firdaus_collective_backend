package com.firdauscollective.backend.repositories;

import com.firdauscollective.backend.models.CartModel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CartRepository extends JpaRepository<CartModel, Long> {
    Optional<CartModel> findByAccount_Id(Long id);

    Optional<CartModel> findByGuestId(String guestId);

    @Modifying(flushAutomatically = true)
    @Query("delete from CartModel cart where cart.id = :cartId")
    int deleteByCartId(@Param("cartId") Long cartId);

    long countByGuestIdNotNull();
}
