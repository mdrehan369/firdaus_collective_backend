package com.firdauscollective.backend.repositories;

import com.firdauscollective.backend.models.AccountModel;
import com.firdauscollective.backend.utils.enums.AccountRole;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AccountRepository
        extends JpaRepository<AccountModel, Long> {

    Optional<AccountModel> findByEmail(String email);

    Page<AccountModel> findByRoleAndIsVerifiedTrue(AccountRole role, Pageable pageable);

    long countByIsVerifiedTrueAndRole(AccountRole accountRole);
}
