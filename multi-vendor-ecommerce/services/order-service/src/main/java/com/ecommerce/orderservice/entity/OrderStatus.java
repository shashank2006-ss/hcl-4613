package com.ecommerce.orderservice.entity;

public enum OrderStatus {
    PENDING_PAYMENT,
    CONFIRMED,
    PROCESSING,
    PARTIALLY_SHIPPED,
    SHIPPED,
    PARTIALLY_DELIVERED,
    DELIVERED,
    CANCELLED,
    REFUND_PENDING,
    REFUNDED
}