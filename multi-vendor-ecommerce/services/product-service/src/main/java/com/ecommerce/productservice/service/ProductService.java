package com.ecommerce.productservice.service;

import com.ecommerce.productservice.client.InventoryClient;
import com.ecommerce.productservice.client.VendorClient;
import com.ecommerce.productservice.client.VendorSummaryDto;
import com.ecommerce.productservice.dto.request.ProductRequest;
import com.ecommerce.productservice.dto.response.ProductInternalResponse;
import com.ecommerce.productservice.dto.response.ProductResponse;
import com.ecommerce.productservice.entity.Category;
import com.ecommerce.productservice.entity.Product;
import com.ecommerce.productservice.entity.ProductImage;
import com.ecommerce.productservice.entity.ProductStatus;
import com.ecommerce.productservice.exception.ApiException;
import com.ecommerce.productservice.repository.CategoryRepository;
import com.ecommerce.productservice.repository.ProductImageRepository;
import com.ecommerce.productservice.repository.ProductRepository;
import feign.FeignException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
public class ProductService {
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ProductImageRepository imageRepository;
    private final VendorClient vendorClient;
    private final InventoryClient inventoryClient;

    public ProductService(
            ProductRepository productRepository,
            CategoryRepository categoryRepository,
            ProductImageRepository imageRepository,
            VendorClient vendorClient,
            InventoryClient inventoryClient) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.imageRepository = imageRepository;
        this.vendorClient = vendorClient;
        this.inventoryClient = inventoryClient;
    }

    @Transactional(readOnly = true)
    public Page<ProductResponse> searchActiveProducts(
            Long categoryId,
            Long vendorId,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            String keyword,
            Pageable pageable) {
        String normalizedKeyword = (keyword == null || keyword.isBlank()) ? null : keyword.trim();
        return productRepository
                .searchActiveProducts(categoryId, vendorId, minPrice, maxPrice, normalizedKeyword, pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public ProductResponse getActiveProductById(Long id) {
        Product product = productRepository.findById(id)
                .filter(p -> p.getStatus() == ProductStatus.ACTIVE && p.getCategory().isActive())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Product not found"));
        return toResponse(product);
    }

    @Transactional(readOnly = true)
    public Page<ProductResponse> getMyProducts(Long authUserId, Pageable pageable) {
        Long vendorId = resolveApprovedVendorId(authUserId);
        return productRepository.findByVendorId(vendorId, pageable).map(this::toResponse);
    }

    @Transactional
    public ProductResponse createProduct(Long authUserId, ProductRequest request) {
        Long vendorId = resolveApprovedVendorId(authUserId);

        String normalizedSku = request.sku().trim().toUpperCase();
        if (productRepository.existsBySku(normalizedSku)) {
            throw new ApiException(HttpStatus.CONFLICT, "SKU already exists: " + normalizedSku);
        }

        Category category = resolveActiveCategory(request.categoryId());

        Product product = new Product();
        product.setVendorId(vendorId);
        product.setStatus(ProductStatus.ACTIVE);
        applyProductFields(product, request, category, normalizedSku);

        Product saved = productRepository.save(product);
        List<ProductImage> savedImages = replaceImages(saved, request.imageUrls());
        try {
            inventoryClient.initInventory(new InventoryClient.InitRequest(saved.getId(), vendorId, 0));
        } catch (FeignException ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Failed to initialize inventory for product");
        }

        // Note: In Module 7 (inventory-service), we will also auto-initialize inventory here!
        return ProductResponse.from(saved, savedImages);
    }

    @Transactional
    public ProductResponse updateProduct(Long authUserId, Long productId, ProductRequest request) {
        Long vendorId = resolveApprovedVendorId(authUserId);

        Product product = productRepository.findByIdAndVendorId(productId, vendorId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Product not found for this vendor"));

        if (product.getStatus() == ProductStatus.BLOCKED) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Product has been blocked by administrator");
        }

        String normalizedSku = request.sku().trim().toUpperCase();
        if (!product.getSku().equals(normalizedSku) && productRepository.existsBySku(normalizedSku)) {
            throw new ApiException(HttpStatus.CONFLICT, "SKU already exists: " + normalizedSku);
        }

        Category category = resolveActiveCategory(request.categoryId());
        applyProductFields(product, request, category, normalizedSku);

        Product saved = productRepository.save(product);
        List<ProductImage> savedImages = (request.imageUrls() != null)
                ? replaceImages(saved, request.imageUrls())
                : imageRepository.findByProductIdOrderByDisplayOrderAscIdAsc(saved.getId());

        return ProductResponse.from(saved, savedImages);
    }

    @Transactional
    public void deactivateProduct(Long authUserId, Long productId) {
        Long vendorId = resolveApprovedVendorId(authUserId);
        Product product = productRepository.findByIdAndVendorId(productId, vendorId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Product not found for this vendor"));

        if (product.getStatus() != ProductStatus.BLOCKED) {
            product.setStatus(ProductStatus.INACTIVE);
            productRepository.save(product);
        }
    }

    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<ProductResponse> listAllProducts(
            org.springframework.data.domain.Pageable pageable) {
        return productRepository.findAll(pageable).map(this::toResponse);
    }

    @Transactional
    public ProductResponse moderateProduct(Long productId, ProductStatus status) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Product not found"));
        product.setStatus(status);
        return toResponse(productRepository.save(product));
    }

    @Transactional(readOnly = true)
    public List<ProductInternalResponse> batchValidate(List<Long> productIds) {
        return productRepository.findAllByIdIn(productIds).stream()
                .map(ProductInternalResponse::from)
                .toList();
    }

    // --- Shared Private Helpers ---

    private Long resolveApprovedVendorId(Long authUserId) {
        try {
            VendorSummaryDto vendor = vendorClient.getVendorByAuthUserId(authUserId);
            if (!"APPROVED".equalsIgnoreCase(vendor.status())) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Vendor account must be APPROVED before managing products");
            }
            return vendor.id();
        } catch (FeignException.NotFound ex) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Vendor profile not found; apply and obtain approval first");
        } catch (FeignException ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Unable to verify vendor status with vendor-service");
        }
    }

    private Category resolveActiveCategory(Long categoryId) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Category not found"));
        if (!category.isActive()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Selected category is inactive");
        }
        return category;
    }

    private void applyProductFields(Product product, ProductRequest request, Category category, String normalizedSku) {
        product.setCategory(category);
        product.setName(request.name().trim());
        product.setDescription(request.description() == null ? null : request.description().trim());
        product.setPrice(request.price());
        product.setSku(normalizedSku);
    }

    private List<ProductImage> replaceImages(Product product, List<String> imageUrls) {
        imageRepository.deleteByProductId(product.getId());
        if (imageUrls == null || imageUrls.isEmpty()) {
            return List.of();
        }
        List<ProductImage> entities = new ArrayList<>();
        for (int i = 0; i < imageUrls.size(); i++) {
            String url = imageUrls.get(i);
            if (url != null && !url.isBlank()) {
                ProductImage img = new ProductImage();
                img.setProduct(product);
                img.setImageUrl(url.trim());
                img.setDisplayOrder(i);
                entities.add(img);
            }
        }
        return imageRepository.saveAll(entities);
    }

    private ProductResponse toResponse(Product product) {
        List<ProductImage> images = imageRepository.findByProductIdOrderByDisplayOrderAscIdAsc(product.getId());
        return ProductResponse.from(product, images);
    }
}