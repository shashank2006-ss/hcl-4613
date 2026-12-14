package com.ecommerce.productservice.repository;

import com.ecommerce.productservice.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {

    boolean existsBySku(String sku);

    Optional<Product> findByIdAndVendorId(Long id, Long vendorId);

    Page<Product> findByVendorId(Long vendorId, Pageable pageable);

    List<Product> findAllByIdIn(List<Long> ids);

    @Query("""
        SELECT p FROM Product p
        WHERE p.status = com.ecommerce.productservice.entity.ProductStatus.ACTIVE
          AND p.category.active = true
          AND (:categoryId IS NULL OR p.category.id = :categoryId)
          AND (:vendorId IS NULL OR p.vendorId = :vendorId)
          AND (:minPrice IS NULL OR p.price >= :minPrice)
          AND (:maxPrice IS NULL OR p.price <= :maxPrice)
          AND (:keyword IS NULL
               OR LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
               OR LOWER(p.description) LIKE LOWER(CONCAT('%', :keyword, '%')))
        """)
    Page<Product> searchActiveProducts(
            @Param("categoryId") Long categoryId,
            @Param("vendorId") Long vendorId,
            @Param("minPrice") BigDecimal minPrice,
            @Param("maxPrice") BigDecimal maxPrice,
            @Param("keyword") String keyword,
            Pageable pageable);
}