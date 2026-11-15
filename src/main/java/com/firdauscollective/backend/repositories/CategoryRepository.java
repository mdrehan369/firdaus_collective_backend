package com.firdauscollective.backend.repositories;

import com.firdauscollective.backend.models.CategoryModel;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<CategoryModel, Integer> {
    boolean existsByName(String name);
    Page<CategoryModel> findByNameContainingIgnoreCase(String name, Pageable pageable);
}
