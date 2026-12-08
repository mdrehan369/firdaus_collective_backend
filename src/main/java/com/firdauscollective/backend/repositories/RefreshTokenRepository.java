package com.firdauscollective.backend.repositories;

import com.firdauscollective.backend.models.RefreshTokenModel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshTokenModel, Long> {
    Optional<RefreshTokenModel> findByToken(String requestToken);
    void deleteByToken(String token);
    void deleteByAccountId(Long accountId);
}
