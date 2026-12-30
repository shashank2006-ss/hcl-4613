package com.ecommerce.vendorservice.service;

import com.ecommerce.vendorservice.client.AuthClient;
import com.ecommerce.vendorservice.client.NotificationClient;
import com.ecommerce.vendorservice.dto.request.*;
import com.ecommerce.vendorservice.dto.response.VendorDocumentResponse;
import com.ecommerce.vendorservice.dto.response.VendorInternalResponse;
import com.ecommerce.vendorservice.dto.response.VendorProfileResponse;
import com.ecommerce.vendorservice.entity.DocumentReviewStatus;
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
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class VendorService {

    private static final Pattern PAN_PATTERN = Pattern.compile("^[A-Z]{5}[0-9]{4}[A-Z]$");
    private static final Pattern GSTIN_PATTERN = Pattern.compile("^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][1-9A-Z]Z[0-9A-Z]$");
    private static final Pattern IFSC_PATTERN = Pattern.compile("^[A-Z]{4}0[A-Z0-9]{6}$");
    private static final Pattern BANK_AC_PATTERN = Pattern.compile("^\\d{9,18}$");

    private static final List<String> BASE_REQUIRED_DOCS = List.of(
            "PAN_CARD",
            "CANCELLED_CHEQUE",
            "ADDRESS_PROOF",
            "GOVT_ID"
    );

    private final VendorProfileRepository vendorRepository;
    private final VendorDocumentRepository documentRepository;
    private final VendorDocumentStorageService documentStorageService;
    private final AuthClient authClient;
    private final NotificationClient notificationClient;
    private final BigDecimal defaultCommissionRate;

    public VendorService(
            VendorProfileRepository vendorRepository,
            VendorDocumentRepository documentRepository,
            VendorDocumentStorageService documentStorageService,
            AuthClient authClient,
            NotificationClient notificationClient,
            @Value("${app.vendor.default-commission-rate}") BigDecimal defaultCommissionRate) {
        this.vendorRepository = vendorRepository;
        this.documentRepository = documentRepository;
        this.documentStorageService = documentStorageService;
        this.authClient = authClient;
        this.notificationClient = notificationClient;
        this.defaultCommissionRate = defaultCommissionRate;
    }

    @Transactional
    public VendorProfileResponse submitApplication(Long authUserId, VendorApplicationRequest request) {
        validateKycFields(request);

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
        validateKycFields(request);
        VendorProfile vendor = vendorRepository.findByAuthUserId(authUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Vendor profile not found"));

        applyBusinessFields(vendor, request);
        return toResponse(vendorRepository.save(vendor));
    }

    @Transactional
    public VendorDocumentResponse addDocument(Long authUserId, VendorDocumentRequest request) {
        VendorProfile vendor = vendorRepository.findByAuthUserId(authUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Submit a vendor application first"));

        return upsertVendorDocument(vendor, request.documentType(), request.fileUrl().trim());
    }

    @Transactional
    public VendorDocumentResponse uploadDocumentFile(Long authUserId, String documentType, MultipartFile file) {
        if (documentType == null || documentType.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Document type is required");
        }
        VendorProfile vendor = vendorRepository.findByAuthUserId(authUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Submit a vendor application first"));

        String filename = documentStorageService.storeDocument(file);
        String relativePath = "/api/vendors/documents/file/" + filename;
        return upsertVendorDocument(vendor, documentType, relativePath);
    }

    @Transactional(readOnly = true)
    public VendorDocumentStorageService.StoredDocument loadDocumentForViewer(
            Long authUserId, String rolesHeader, String filename) {
        boolean isAdmin = rolesHeader != null && Arrays.stream(rolesHeader.split(","))
                .map(String::trim)
                .anyMatch("ROLE_ADMIN"::equals);

        if (!isAdmin) {
            boolean ownsDoc = documentRepository.existsByFileUrlEndingWithAndVendorAuthUserId("/" + filename, authUserId);
            if (!ownsDoc) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Not authorized to access this KYC document");
            }
        }
        return documentStorageService.loadDocument(filename);
    }

    @Transactional(readOnly = true)
    public Page<VendorProfileResponse> listVendors(VendorStatus status, Pageable pageable) {
        Page<VendorProfile> page = (status != null)
                ? vendorRepository.findByStatus(status, pageable)
                : vendorRepository.findAll(pageable);
        return page.map(this::toResponse);
    }

    @Transactional
    public VendorDocumentResponse reviewDocument(Long vendorId, Long documentId, DocumentReviewRequest request) {
        VendorProfile vendor = vendorRepository.findById(vendorId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Vendor not found"));
        VendorDocument doc = documentRepository.findByIdAndVendorId(documentId, vendorId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Vendor document not found"));

        doc.setReviewStatus(request.status());
        doc.setReviewRemarks(request.remarks() == null ? null : request.remarks().trim());
        doc.setReviewedAt(Instant.now());
        VendorDocument saved = documentRepository.save(doc);

        if (request.status() == DocumentReviewStatus.REJECTED) {
            String reason = (saved.getReviewRemarks() != null && !saved.getReviewRemarks().isBlank())
                    ? saved.getReviewRemarks()
                    : "Please upload a clearer valid copy.";
            sendNotificationSafely(
                    vendor.getAuthUserId(),
                    "VENDOR_DOCUMENT_REJECTED",
                    "Seller KYC document rejected: " + saved.getDocumentType(),
                    "Your " + saved.getDocumentType() + " document for " + vendor.getBusinessName()
                            + " was rejected. Reason: " + reason
            );
        }
        return VendorDocumentResponse.from(saved);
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

        if (request.decision() == VendorDecision.APPROVE) {
            List<VendorDocument> docs = documentRepository.findByVendorIdOrderByUploadedAtDesc(vendor.getId());
            ensureKycComplianceBeforeApproval(vendor, docs);
            Instant now = Instant.now();
            docs.stream()
                    .filter(d -> d.getReviewStatus() == DocumentReviewStatus.PENDING)
                    .forEach(d -> {
                        d.setReviewStatus(DocumentReviewStatus.VERIFIED);
                        d.setReviewedAt(now);
                    });
            documentRepository.saveAll(docs);
        }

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

    private VendorDocumentResponse upsertVendorDocument(VendorProfile vendor, String rawType, String fileUrl) {
        String docType = rawType.trim().toUpperCase();
        VendorDocument doc = documentRepository.findByVendorIdAndDocumentType(vendor.getId(), docType)
                .orElseGet(() -> {
                    VendorDocument created = new VendorDocument();
                    created.setVendor(vendor);
                    created.setDocumentType(docType);
                    return created;
                });

        doc.setFileUrl(fileUrl);
        doc.setReviewStatus(DocumentReviewStatus.PENDING);
        doc.setReviewRemarks(null);
        doc.setReviewedAt(null);
        doc.setUploadedAt(Instant.now());
        return VendorDocumentResponse.from(documentRepository.save(doc));
    }

    private void validateKycFields(VendorApplicationRequest request) {
        String pan = request.panNumber().trim().toUpperCase();
        if (!PAN_PATTERN.matcher(pan).matches()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Enter a valid 10-character PAN (e.g. ABCDE1234F)");
        }
        if (!request.gstExempt()) {
            if (request.gstin() == null || request.gstin().isBlank()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "GSTIN is required unless you declare GST Exemption");
            }
            String gst = request.gstin().trim().toUpperCase();
            if (!GSTIN_PATTERN.matcher(gst).matches()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Enter a valid 15-character GSTIN (e.g. 29ABCDE1234F1Z5)");
            }
        }
        String bankAc = request.bankAccountNumber().trim().replaceAll("\\s+", "");
        if (!BANK_AC_PATTERN.matcher(bankAc).matches()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Enter a valid bank account number (9 to 18 digits)");
        }
        String ifsc = request.bankIfscCode().trim().toUpperCase();
        if (!IFSC_PATTERN.matcher(ifsc).matches()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Enter a valid 11-character IFSC code (e.g. HDFC0001234)");
        }
    }

    private void ensureKycComplianceBeforeApproval(VendorProfile vendor, List<VendorDocument> docs) {
        if (isBlank(vendor.getPanNumber())
                || isBlank(vendor.getBankAccountNumber())
                || isBlank(vendor.getBankIfscCode())
                || isBlank(vendor.getRegisteredAddress())
                || (!vendor.isGstExempt() && isBlank(vendor.getGstin()))) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "Cannot approve vendor: PAN, Bank Account/IFSC, Registered Address, and GSTIN (or GST Exemption) must be completed."
            );
        }

        List<String> rejected = docs.stream()
                .filter(d -> d.getReviewStatus() == DocumentReviewStatus.REJECTED)
                .map(VendorDocument::getDocumentType)
                .toList();
        if (!rejected.isEmpty()) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "Cannot approve vendor while KYC documents are rejected: " + String.join(", ", rejected)
            );
        }

        List<String> missing = computeMissingRequiredDocuments(vendor, docs);
        if (!missing.isEmpty()) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "Cannot approve vendor until mandatory KYC documents are uploaded: " + String.join(", ", missing)
            );
        }
    }

    private List<String> computeMissingRequiredDocuments(VendorProfile vendor, List<VendorDocument> docs) {
        Set<String> presentNonRejected = new HashSet<>();
        for (VendorDocument doc : docs) {
            if (doc.getReviewStatus() != DocumentReviewStatus.REJECTED) {
                presentNonRejected.add(doc.getDocumentType().toUpperCase());
            }
        }

        List<String> missing = new ArrayList<>();
        for (String req : BASE_REQUIRED_DOCS) {
            if (!presentNonRejected.contains(req)) {
                missing.add(req);
            }
        }
        if (!vendor.isGstExempt() && !presentNonRejected.contains("GST_CERT")) {
            missing.add("GST_CERT");
        }
        return missing;
    }

    private void applyBusinessFields(VendorProfile vendor, VendorApplicationRequest request) {
        vendor.setBusinessName(request.businessName().trim());
        vendor.setBusinessEmail(request.businessEmail().trim().toLowerCase());
        vendor.setBusinessPhone(request.businessPhone().trim());
        vendor.setDescription(request.description() == null ? null : request.description().trim());
        vendor.setBusinessType(request.businessType().trim().toUpperCase());
        vendor.setPanNumber(request.panNumber().trim().toUpperCase());
        vendor.setGstExempt(request.gstExempt());
        vendor.setGstin(request.gstExempt() || request.gstin() == null || request.gstin().isBlank()
                ? null
                : request.gstin().trim().toUpperCase());
        vendor.setBankAccountHolderName(request.bankAccountHolderName().trim());
        vendor.setBankAccountNumber(request.bankAccountNumber().trim().replaceAll("\\s+", ""));
        vendor.setBankIfscCode(request.bankIfscCode().trim().toUpperCase());
        vendor.setRegisteredAddress(request.registeredAddress().trim());
        vendor.setPickupAddress(request.pickupAddress().trim());
        vendor.setGovernmentIdType(request.governmentIdType().trim().toUpperCase());
        vendor.setGovernmentIdNumber(request.governmentIdNumber().trim());
        vendor.setSignatoryName(request.signatoryName().trim());
    }

    private VendorProfileResponse toResponse(VendorProfile vendor) {
        List<VendorDocument> docs = documentRepository.findByVendorIdOrderByUploadedAtDesc(vendor.getId());
        List<String> missing = computeMissingRequiredDocuments(vendor, docs);
        return VendorProfileResponse.from(vendor, docs, missing);
    }

    private boolean isBlank(String val) {
        return val == null || val.isBlank();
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
