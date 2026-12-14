package com.ecommerce.orderservice.dto.response;

import com.ecommerce.orderservice.entity.OrderStatus;
import com.ecommerce.orderservice.entity.VendorOrder;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record VendorOrderResponse(
        Long vendorOrderId,
        Long orderId,
        String orderNumber,
        Long vendorId,
        BigDecimal subtotal,
        BigDecimal commissionRate,
        BigDecimal commission,
        BigDecimal vendorPayable,
        OrderStatus status,
        List<OrderItemResponse> items,
        Instant createdAt,
        Instant updatedAt
) {
    public static VendorOrderResponse from(VendorOrder vo, List<OrderItemResponse> items) {
        return new VendorOrderResponse(
                vo.getId(),
                vo.getOrder().getId(),
                vo.getOrder().getOrderNumber(),
                vo.getVendorId(),
                vo.getSubtotal(),
                vo.getCommissionRate(),
                vo.getCommission(),
                vo.getVendorPayable(),
                vo.getStatus(),
                items,
                vo.getCreatedAt(),
                vo.getUpdatedAt()
        );
    }
}