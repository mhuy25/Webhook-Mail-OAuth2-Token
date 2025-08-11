package com.example.VpBankMailOAuth2Token.repository;

import com.example.VpBankMailOAuth2Token.entity.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {
    Optional<RefreshToken> findByMsRefreshToken(String msRefreshToken);

    Optional<RefreshToken> findByMsEmail(String msEmail);
}
