package com.firdauscollective.backend.repositories;

import com.firdauscollective.backend.models.AddressModel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AddressRepository extends JpaRepository<AddressModel, Long> {
    List<AddressModel> findByAccount_Id(Long id);
    Optional<AddressModel> findByIdAndAccount_Id(
            Long addressId,
            Long accountId
    );
}
