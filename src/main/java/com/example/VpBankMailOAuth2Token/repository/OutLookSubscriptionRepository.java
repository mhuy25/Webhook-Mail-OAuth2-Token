package com.example.VpBankMailOAuth2Token.repository;

import com.example.VpBankMailOAuth2Token.entity.OutLookSubscription;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OutLookSubscriptionRepository extends JpaRepository<OutLookSubscription, Long> {
    Optional<OutLookSubscription> findByEmail(String email);
    Optional<OutLookSubscription> findByResource(String resource);
    Optional<OutLookSubscription> findByUserId(String userId);
}
