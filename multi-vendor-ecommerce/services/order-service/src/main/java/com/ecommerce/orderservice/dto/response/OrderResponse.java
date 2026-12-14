package com.ecommerce.orderservice.dto.response;

import com.ecommerce.orderservice.client.PaymentClient;
import com.ecommerce.orderservice.entity.Order;
import com.ecommerce.orderservice.entity.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(
        Long parentOrderId,
        String orderNumber,
        Long customerId,
        OrderStatus status,
        BigDecimal totalAmount,
        String shippingAddressSnapshot,
        List<VendorOrderResponse> vendorSuborders,
        PaymentClient.PaymentInitDto payment,
        Instant createdAt,
        Instant updatedAt
) {
    public static OrderResponse from(
            Order order,
            List<VendorOrderResponse> suborders,
            PaymentClient.PaymentInitDto payment) {
        return new OrderResponse(
                order.getId(),
                order.getOrderNumber(),
                order.getCustomerId(),
                order.getStatus(),
                order.getTotalAmount(),
                order.getShippingAddressSnapshot(),
                suborders,
                payment,
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
    }
}