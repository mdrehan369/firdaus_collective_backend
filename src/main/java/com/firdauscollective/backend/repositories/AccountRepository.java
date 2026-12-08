package com.firdauscollective.backend.repositories;

import com.firdauscollective.backend.models.AccountModel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AccountRepository
        extends JpaRepository<AccountModel, Integer> {

    Optional<AccountModel> findByEmail(String email);
}
