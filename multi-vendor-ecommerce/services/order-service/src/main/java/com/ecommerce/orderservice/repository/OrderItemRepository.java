package com.ecommerce.orderservice.repository;

import com.ecommerce.orderservice.entity.OrderItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    List<OrderItem> findByVendorOrderIdOrderByIdAsc(Long vendorOrderId);

    Optional<OrderItem> findByIdAndVendorOrderOrderCustomerId(Long id, Long customerId);
}