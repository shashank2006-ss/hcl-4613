package com.ecommerce.vendorservice.service;

import com.ecommerce.vendorservice.client.AuthClient;
import com.ecommerce.vendorservice.client.NotificationClient;
import com.ecommerce.vendorservice.dto.request.*;
import com.ecommerce.vendorservice.dto.response.VendorDocumentResponse;
import com.ecommerce.vendorservice.dto.response.VendorInternalResponse;
import com.ecommerce.vendorservice.dto.response.VendorProfileResponse;
import com.ecommerce.vendorservice.entity.VendorDocument;
import com.ecommerce.vendorservice.entity.VendorProfile;
import com.ecommerce.vendorservice.entity.VendorStatus;
import com.ecommerce.vendorservice.exception.ApiException;
import com.ecommerce.vendorservice.repository.VendorDocumentRepository;
import com.ecommerce.vendorservice.repository.VendorProfileRepository;
import feign.FeignException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class VendorService {

    private final VendorProfileRepository vendorRepository;
    private final VendorDocumentRepository documentRepository;
    private final AuthClient authClient;
    private final NotificationClient notificationClient;
    private final BigDecimal defaultCommissionRate;

    public VendorService(
            VendorProfileRepository vendorRepository,
            VendorDocumentRepository documentRepository,
            AuthClient authClient,
            NotificationClient notificationClient,
            @Value("${app.vendor.default-commission-rate}") BigDecimal defaultCommissionRate) {
        this.vendorRepository = vendorRepository;
        this.documentRepository = documentRepository;
        this.authClient = authClient;
        this.notificationClient = notificationClient;
        this.defaultCommissionRate = defaultCommissionRate;
    }

    @Transactional
    public VendorProfileResponse submitApplication(Long authUserId, VendorApplicationRequest request) {
        VendorProfile vendor = vendorRepository.findByAuthUserId(authUserId)
                .map(existing -> {
                    if (existing.getStatus() == VendorStatus.PENDING) {
                        throw new ApiException(HttpStatus.CONFLICT, "Vendor application is already pending review");
                    }
                    if (existing.getStatus() == VendorStatus.APPROVED) {
                        throw new ApiException(HttpStatus.CONFLICT, "Vendor account is already approved");
                    }
                    if (existing.getStatus() == VendorStatus.SUSPENDED) {
                        throw new ApiException(HttpStatus.FORBIDDEN, "Suspended vendor cannot reapply");
                    }
                    existing.setStatus(VendorStatus.PENDING);
                    existing.setRemarks(null);
                    return existing;
                })
                .orElseGet(() -> {
                    VendorProfile created = new VendorProfile();
                    created.setAuthUserId(authUserId);
                    created.setStatus(VendorStatus.PENDING);
                    created.setCommissionRate(defaultCommissionRate);
                    return created;
                });

        applyBusinessFields(vendor, request);
        VendorProfile saved = vendorRepository.save(vendor);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public VendorProfileResponse getMyProfile(Long authUserId) {
        VendorProfile vendor = vendorRepository.findByAuthUserId(authUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Vendor profile not found"));
        return toResponse(vendor);
    }

    @Transactional
    public VendorProfileResponse updateMyProfile(Long authUserId, VendorApplicationRequest request) {
        VendorProfile vendor = vendorRepository.findByAuthUserId(authUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Vendor profile not found"));

        applyBusinessFields(vendor, request);
        return toResponse(vendorRepository.save(vendor));
    }

    @Transactional
    public VendorDocumentResponse addDocument(Long authUserId, VendorDocumentRequest request) {
        VendorProfile vendor = vendorRepository.findByAuthUserId(authUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Submit a vendor application first"));

        VendorDocument doc = new VendorDocument();
        doc.setVendor(vendor);
        doc.setDocumentType(request.documentType().trim().toUpperCase());
        doc.setFileUrl(request.fileUrl().trim());

        return VendorDocumentResponse.from(documentRepository.save(doc));
    }

    @Transactional(readOnly = true)
    public Page<VendorProfileResponse> listVendors(VendorStatus status, Pageable pageable) {
        Page<VendorProfile> page = (status != null)
                ? vendorRepository.findByStatus(status, pageable)
                : vendorRepository.findAll(pageable);
        return page.map(this::toResponse);
    }

    @Transactional
    public VendorProfileResponse decideVendor(Long vendorId, VendorDecisionRequest request) {
        VendorProfile vendor = vendorRepository.findById(vendorId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Vendor not found"));

        VendorStatus targetStatus = switch (request.decision()) {
            case APPROVE -> VendorStatus.APPROVED;
            case REJECT -> VendorStatus.REJECTED;
            case SUSPEND -> VendorStatus.SUSPENDED;
        };

        vendor.setStatus(targetStatus);
        vendor.setRemarks(request.remarks());
        VendorProfile saved = vendorRepository.save(vendor);

        if (request.decision() == VendorDecision.APPROVE) {
            try {
                authClient.grantVendorRole(saved.getAuthUserId());
            } catch (FeignException ex) {
                throw new ApiException(HttpStatus.BAD_GATEWAY,
                        "Vendor role assignment failed in auth-service; please retry approval");
            }
        }
        sendNotificationSafely(
                saved.getAuthUserId(),
                "VENDOR_" + saved.getStatus().name(),
                "Vendor application " + saved.getStatus().name().toLowerCase(),
                "Your vendor account (" + saved.getBusinessName() + ") status is now " + saved.getStatus().name() + "."
        );
        return toResponse(saved);
    }

    @Transactional
    public VendorProfileResponse updateCommission(Long vendorId, BigDecimal commissionRate) {
        VendorProfile vendor = vendorRepository.findById(vendorId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Vendor not found"));

        vendor.setCommissionRate(commissionRate);
        return toResponse(vendorRepository.save(vendor));
    }

    @Transactional(readOnly = true)
    public VendorInternalResponse getInternalByAuthUserId(Long authUserId) {
        VendorProfile vendor = vendorRepository.findByAuthUserId(authUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Vendor not found for user"));
        return VendorInternalResponse.from(vendor);
    }

    @Transactional(readOnly = true)
    public VendorInternalResponse getInternalById(Long vendorId) {
        VendorProfile vendor = vendorRepository.findById(vendorId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Vendor not found"));
        return VendorInternalResponse.from(vendor);
    }

    private void applyBusinessFields(VendorProfile vendor, VendorApplicationRequest request) {
        vendor.setBusinessName(request.businessName().trim());
        vendor.setBusinessEmail(request.businessEmail().trim().toLowerCase());
        vendor.setBusinessPhone(request.businessPhone().trim());
        vendor.setDescription(request.description() == null ? null : request.description().trim());
    }

    private VendorProfileResponse toResponse(VendorProfile vendor) {
        List<VendorDocument> docs = documentRepository.findByVendorIdOrderByUploadedAtDesc(vendor.getId());
        return VendorProfileResponse.from(vendor, docs);
    }

    private void sendNotificationSafely(Long userId, String type, String subject, String message) {
        try {
            notificationClient.sendNotification(
                    new NotificationClient.NotificationRequest(userId, type, subject, message, true));
        } catch (Exception ignored) {
            // Notification delivery is best-effort and must not fail vendor administration.
        }
    }
}
