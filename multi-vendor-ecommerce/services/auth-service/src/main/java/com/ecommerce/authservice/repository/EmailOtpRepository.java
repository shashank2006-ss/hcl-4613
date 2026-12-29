package com.ecommerce.authservice.repository;

import com.ecommerce.authservice.entity.EmailOtp;
import com.ecommerce.authservice.entity.OtpPurpose;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface EmailOtpRepository extends JpaRepository<EmailOtp, Long> {

    Optional<EmailOtp> findByChallengeTokenHashAndPurpose(String challengeTokenHash, OtpPurpose purpose);

    Optional<EmailOtp> findTopByUserIdAndPurposeAndConsumedAtIsNullOrderByCreatedAtDesc(Long userId, OtpPurpose purpose);

    @Modifying
    @Query("UPDATE EmailOtp o SET o.consumedAt = :now WHERE o.user.id = :userId AND o.purpose = :purpose AND o.consumedAt IS NULL")
    int invalidateActiveOtps(@Param("userId") Long userId, @Param("purpose") OtpPurpose purpose, @Param("now") Instant now);
}
