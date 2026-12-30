package com.ecommerce.vendorservice.service;

import com.ecommerce.vendorservice.client.AuthClient;
import com.ecommerce.vendorservice.client.NotificationClient;
import com.ecommerce.vendorservice.dto.request.*;
import com.ecommerce.vendorservice.dto.response.VendorProfileResponse;
import com.ecommerce.vendorservice.entity.DocumentReviewStatus;
import com.ecommerce.vendorservice.entity.VendorDocument;
import com.ecommerce.vendorservice.entity.VendorProfile;
import com.ecommerce.vendorservice.entity.VendorStatus;
import com.ecommerce.vendorservice.exception.ApiException;
import com.ecommerce.vendorservice.repository.VendorDocumentRepository;
import com.ecommerce.vendorservice.repository.VendorProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VendorServiceTest {

    @Mock private VendorProfileRepository vendorRepository;
    @Mock private VendorDocumentRepository documentRepository;
    @Mock private VendorDocumentStorageService storageService;
    @Mock private AuthClient authClient;
    @Mock private NotificationClient notificationClient;

    private VendorService vendorService;

    @BeforeEach
    void setUp() {
        vendorService = new VendorService(
                vendorRepository,
                documentRepository,
                storageService,
                authClient,
                notificationClient,
                BigDecimal.valueOf(10)
        );
    }

    private VendorApplicationRequest validKycRequest(boolean gstExempt) {
        return new VendorApplicationRequest(
                "Sharma Electronics",
                "seller@example.com",
                "+919876543210",
                "Electronics and audio accessories",
                "SOLE_PROPRIETOR",
                "ABCDE1234F",
                gstExempt,
                gstExempt ? "" : "29ABCDE1234F1Z5",
                "Rahul Sharma",
                "123456789012",
                "HDFC0001234",
                "42 MG Road, Bengaluru, KA 560001",
                "42 MG Road, Bengaluru, KA 560001",
                "AADHAAR",
                "XXXX-XXXX-4321",
                "Rahul Sharma"
        );
    }

    @Test
    void rejectsInvalidPanAndIfsc() {
        VendorApplicationRequest badPan = new VendorApplicationRequest(
                "Store", "s@example.com", "9876543210", "", "SOLE_PROPRIETOR",
                "INVALIDPAN", true, "", "Rahul", "1234567890", "HDFC0001234",
                "Addr", "Addr", "AADHAAR", "4321", "Rahul"
        );
        ApiException ex = assertThrows(ApiException.class, () -> vendorService.submitApplication(10L, badPan));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    void blocksApprovalUntilMandatoryKycDocsUploaded() {
        VendorProfile vendor = new VendorProfile();
        vendor.setId(5L);
        vendor.setAuthUserId(10L);
        vendor.setBusinessName("Sharma Electronics");
        vendor.setPanNumber("ABCDE1234F");
        vendor.setGstExempt(false);
        vendor.setGstin("29ABCDE1234F1Z5");
        vendor.setBankAccountNumber("123456789012");
        vendor.setBankIfscCode("HDFC0001234");
        vendor.setRegisteredAddress("42 MG Road");
        vendor.setStatus(VendorStatus.PENDING);

        when(vendorRepository.findById(5L)).thenReturn(Optional.of(vendor));
        when(documentRepository.findByVendorIdOrderByUploadedAtDesc(5L)).thenReturn(List.of());

        ApiException ex = assertThrows(
                ApiException.class,
                () -> vendorService.decideVendor(5L, new VendorDecisionRequest(VendorDecision.APPROVE, "OK"))
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        assertTrue(ex.getMessage().contains("PAN_CARD"));
        verifyNoInteractions(authClient);
    }

    @Test
    void approvesVendorWhenAllMandatoryDocsPresentAndVerifiesPendingDocs() {
        VendorProfile vendor = new VendorProfile();
        vendor.setId(5L);
        vendor.setAuthUserId(10L);
        vendor.setBusinessName("Sharma Electronics");
        vendor.setPanNumber("ABCDE1234F");
        vendor.setGstExempt(true);
        vendor.setBankAccountNumber("123456789012");
        vendor.setBankIfscCode("HDFC0001234");
        vendor.setRegisteredAddress("42 MG Road");
        vendor.setStatus(VendorStatus.PENDING);

        List<VendorDocument> docs = List.of("PAN_CARD", "CANCELLED_CHEQUE", "ADDRESS_PROOF", "GOVT_ID").stream()
                .map(type -> {
                    VendorDocument d = new VendorDocument();
                    d.setVendor(vendor);
                    d.setDocumentType(type);
                    d.setFileUrl("/api/vendors/documents/file/" + type + ".pdf");
                    d.setReviewStatus(DocumentReviewStatus.PENDING);
                    return d;
                })
                .toList();

        when(vendorRepository.findById(5L)).thenReturn(Optional.of(vendor));
        when(documentRepository.findByVendorIdOrderByUploadedAtDesc(5L)).thenReturn(docs);
        when(vendorRepository.save(any(VendorProfile.class))).thenAnswer(inv -> inv.getArgument(0));

        VendorProfileResponse resp = vendorService.decideVendor(
                5L, new VendorDecisionRequest(VendorDecision.APPROVE, "All KYC verified"));

        assertEquals(VendorStatus.APPROVED, resp.status());
        assertTrue(resp.missingRequiredDocuments().isEmpty());
        docs.forEach(d -> assertEquals(DocumentReviewStatus.VERIFIED, d.getReviewStatus()));
        verify(authClient).grantVendorRole(10L);
    }

    @Test
    void submitsValidGstExemptKycApplication() {
        when(vendorRepository.findByAuthUserId(22L)).thenReturn(Optional.empty());
        when(vendorRepository.save(any(VendorProfile.class))).thenAnswer(inv -> {
            VendorProfile v = inv.getArgument(0);
            v.setId(9L);
            return v;
        });
        when(documentRepository.findByVendorIdOrderByUploadedAtDesc(9L)).thenReturn(List.of());

        VendorProfileResponse resp = vendorService.submitApplication(22L, validKycRequest(true));
        assertTrue(resp.gstExempt());
        assertEquals("ABCDE1234F", resp.panNumber());
        assertEquals(4, resp.missingRequiredDocuments().size());
    }
}
