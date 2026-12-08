package com.firdauscollective.backend.repositories;

import com.firdauscollective.backend.models.WishlistModel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface WishlistRepository extends JpaRepository<WishlistModel, Long> {
    Optional<WishlistModel> findByProductIdAndAccountId(Long productId, Long accountId);
}
