package com.ecommerce.vendorservice.repository;

import com.ecommerce.vendorservice.entity.VendorProfile;
import com.ecommerce.vendorservice.entity.VendorStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface VendorProfileRepository extends JpaRepository<VendorProfile, Long> {

    Optional<VendorProfile> findByAuthUserId(Long authUserId);

    boolean existsByAuthUserId(Long authUserId);

    Page<VendorProfile> findByStatus(VendorStatus status, Pageable pageable);
}
