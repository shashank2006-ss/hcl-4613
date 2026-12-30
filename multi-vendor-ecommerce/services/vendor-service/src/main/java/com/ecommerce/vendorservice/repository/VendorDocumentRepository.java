package com.ecommerce.vendorservice.repository;

import com.ecommerce.vendorservice.entity.VendorDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VendorDocumentRepository extends JpaRepository<VendorDocument, Long> {

    List<VendorDocument> findByVendorIdOrderByUploadedAtDesc(Long vendorId);

    Optional<VendorDocument> findByIdAndVendorId(Long id, Long vendorId);

    Optional<VendorDocument> findByVendorIdAndDocumentType(Long vendorId, String documentType);

    boolean existsByFileUrlEndingWithAndVendorAuthUserId(String suffix, Long authUserId);
}
