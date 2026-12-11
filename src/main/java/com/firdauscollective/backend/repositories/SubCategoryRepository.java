package com.firdauscollective.backend.repositories;

import com.firdauscollective.backend.models.SubCategoryModel;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubCategoryRepository extends JpaRepository<SubCategoryModel, Integer> {
    boolean existsByNameAndCategoryId(String name, int category_id);

    boolean existsByName(String normalizedName);
}
