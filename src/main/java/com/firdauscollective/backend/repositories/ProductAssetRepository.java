package com.firdauscollective.backend.repositories;

import com.firdauscollective.backend.models.ProductAssetModel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface ProductAssetRepository extends JpaRepository<ProductAssetModel, Long> {
    List<ProductAssetModel> findByAsset_IdIn(Collection<Long> ids);
}
