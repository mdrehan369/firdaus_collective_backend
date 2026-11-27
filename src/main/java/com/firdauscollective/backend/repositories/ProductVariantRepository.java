package com.firdauscollective.backend.repositories;

import com.firdauscollective.backend.models.ProductVariantModel;
import com.firdauscollective.backend.utils.enums.ProductSizeUnit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProductVariantRepository extends JpaRepository<ProductVariantModel, Long> {
    boolean existsByProductIdAndUnitAndSizeAndIdNot(Long productId, ProductSizeUnit unit, Float size, Long id);
}
