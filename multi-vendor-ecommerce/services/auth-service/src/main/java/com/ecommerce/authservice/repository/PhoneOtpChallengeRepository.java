package com.ecommerce.authservice.repository;

import com.ecommerce.authservice.entity.PhoneOtpChallenge;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface PhoneOtpChallengeRepository extends JpaRepository<PhoneOtpChallenge, Long> {

    Optional<PhoneOtpChallenge> findByChallengeTokenHash(String challengeTokenHash);

    @Modifying
    @Query("UPDATE PhoneOtpChallenge p SET p.consumedAt = :now WHERE p.phoneNumber = :phoneNumber AND p.consumedAt IS NULL")
    int invalidateActiveChallenges(@Param("phoneNumber") String phoneNumber, @Param("now") Instant now);
}
