package com.firdauscollective.backend.repositories;

import com.firdauscollective.backend.models.ProductColorModel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProductColorRepository extends JpaRepository<ProductColorModel, Long> {
    List<ProductColorModel> findByProduct_Id(Long id);
}
