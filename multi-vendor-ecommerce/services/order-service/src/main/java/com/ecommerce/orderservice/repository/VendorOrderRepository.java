package com.ecommerce.orderservice.repository;

import com.ecommerce.orderservice.entity.OrderStatus;
import com.ecommerce.orderservice.entity.VendorOrder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VendorOrderRepository extends JpaRepository<VendorOrder, Long> {

    List<VendorOrder> findByOrderIdOrderByIdAsc(Long orderId);

    Optional<VendorOrder> findByIdAndOrderIdAndOrderCustomerId(Long id, Long orderId, Long customerId);

    Optional<VendorOrder> findByIdAndVendorId(Long id, Long vendorId);

    Page<VendorOrder> findByVendorIdOrderByCreatedAtDesc(Long vendorId, Pageable pageable);

    Page<VendorOrder> findByVendorIdAndStatusOrderByCreatedAtDesc(Long vendorId, OrderStatus status, Pageable pageable);

    List<VendorOrder> findByVendorId(Long vendorId);
}