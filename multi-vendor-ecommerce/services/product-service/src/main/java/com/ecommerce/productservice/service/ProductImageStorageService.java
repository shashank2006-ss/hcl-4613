package com.ecommerce.productservice.service;

import com.ecommerce.productservice.exception.ApiException;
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
public class ProductImageStorageService {

    private static final Map<String, String> ALLOWED_CONTENT_TYPES = Map.of(
            "image/jpeg", "jpg",
            "image/jpg", "jpg",
            "image/png", "png",
            "image/webp", "webp",
            "image/gif", "gif"
    );

    private final Path uploadRoot;

    public ProductImageStorageService(@Value("${app.upload.dir:uploads/products}") String uploadDir) {
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.uploadRoot);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not initialize product image upload directory", ex);
        }
    }

    public String storeImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Image file is required");
        }
        String contentType = file.getContentType() == null ? "" : file.getContentType().toLowerCase();
        String ext = ALLOWED_CONTENT_TYPES.get(contentType);
        if (ext == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only JPG, PNG, WEBP, or GIF images are allowed");
        }

        String filename = UUID.randomUUID() + "." + ext;
        Path target = uploadRoot.resolve(filename).normalize();
        if (!target.startsWith(uploadRoot)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid target filename");
        }

        try (InputStream in = file.getInputStream()) {
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to store product image");
        }
        return filename;
    }

    public StoredImage loadImage(String filename) {
        if (filename == null || !filename.matches("^[a-zA-Z0-9._-]+$") || filename.contains("..")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid image filename");
        }

        Path filePath = uploadRoot.resolve(filename).normalize();
        if (!filePath.startsWith(uploadRoot) || !Files.exists(filePath)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Product image not found");
        }

        try {
            Resource resource = new UrlResource(filePath.toUri());
            MediaType mediaType = MediaType.APPLICATION_OCTET_STREAM;
            try {
                String probed = Files.probeContentType(filePath);
                if (probed != null) {
                    mediaType = MediaType.parseMediaType(probed);
                }
            } catch (IOException ignored) {
                // Fall back to application/octet-stream when OS MIME probe is unavailable
            }
            return new StoredImage(resource, mediaType);
        } catch (MalformedURLException ex) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Product image not found");
        }
    }

    public record StoredImage(Resource resource, MediaType mediaType) {
    }
}
