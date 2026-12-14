package com.ecommerce.vendorservice.repository;

import com.ecommerce.vendorservice.entity.VendorDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface VendorDocumentRepository extends JpaRepository<VendorDocument, Long> {

    List<VendorDocument> findByVendorIdOrderByUploadedAtDesc(Long vendorId);
}
