package com.ecommerce.vendorservice.service;

import com.ecommerce.vendorservice.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;

@Service
public class VendorDocumentStorageService {

    private static final Map<String, String> ALLOWED_CONTENT_TYPES = Map.of(
            "image/jpeg", "jpg",
            "image/jpg", "jpg",
            "image/png", "png",
            "image/webp", "webp",
            "application/pdf", "pdf"
    );

    private final Path uploadRoot;

    public VendorDocumentStorageService(@Value("${app.upload.dir:uploads/vendor-docs}") String uploadDir) {
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.uploadRoot);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not initialize vendor document directory", ex);
        }
    }

    public String storeDocument(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Document file is required");
        }
        String contentType = file.getContentType() == null ? "" : file.getContentType().toLowerCase();
        String ext = ALLOWED_CONTENT_TYPES.get(contentType);
        if (ext == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only PDF, JPG, PNG, or WEBP files are allowed");
        }

        String filename = UUID.randomUUID() + "." + ext;
        Path target = uploadRoot.resolve(filename).normalize();
        if (!target.startsWith(uploadRoot)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid target filename");
        }

        try (InputStream in = file.getInputStream()) {
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to store verification document");
        }
        return filename;
    }

    public StoredDocument loadDocument(String filename) {
        if (filename == null || !filename.matches("^[a-zA-Z0-9._-]+$") || filename.contains("..")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid document filename");
        }

        Path filePath = uploadRoot.resolve(filename).normalize();
        if (!filePath.startsWith(uploadRoot) || !Files.exists(filePath)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Verification document not found");
        }

        try {
            Resource resource = new UrlResource(filePath.toUri());
            MediaType mediaType = filename.toLowerCase().endsWith(".pdf")
                    ? MediaType.APPLICATION_PDF
                    : MediaType.APPLICATION_OCTET_STREAM;
            try {
                String probed = Files.probeContentType(filePath);
                if (probed != null) {
                    mediaType = MediaType.parseMediaType(probed);
                }
            } catch (IOException ignored) {
            }
            return new StoredDocument(resource, mediaType);
        } catch (MalformedURLException ex) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Verification document not found");
        }
    }

    public record StoredDocument(Resource resource, MediaType mediaType) {
    }
}
