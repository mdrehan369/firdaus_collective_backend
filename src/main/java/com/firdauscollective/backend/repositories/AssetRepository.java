package com.firdauscollective.backend.repositories;

import com.firdauscollective.backend.models.AssetModel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface AssetRepository extends JpaRepository<AssetModel, Long> {
    Long countByIdIn(Collection<Long> assetIds);

    List<AssetModel> findByIdInAndIsAssignedTrue(Collection<Long> ids);
}
