package com.ecommerce.orderservice.service;

import com.ecommerce.orderservice.client.*;
import com.ecommerce.orderservice.dto.request.CheckoutRequest;
import com.ecommerce.orderservice.dto.response.*;
import com.ecommerce.orderservice.entity.Order;
import com.ecommerce.orderservice.entity.OrderItem;
import com.ecommerce.orderservice.entity.OrderStatus;
import com.ecommerce.orderservice.entity.VendorOrder;
import com.ecommerce.orderservice.exception.ApiException;
import com.ecommerce.orderservice.repository.OrderItemRepository;
import com.ecommerce.orderservice.repository.OrderRepository;
import com.ecommerce.orderservice.repository.VendorOrderRepository;
import feign.FeignException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final VendorOrderRepository vendorOrderRepository;
    private final OrderItemRepository orderItemRepository;
    private final CartClient cartClient;
    private final UserClient userClient;
    private final ProductClient productClient;
    private final VendorClient vendorClient;
    private final InventoryClient inventoryClient;
    private final PaymentClient paymentClient;
    private final NotificationClient notificationClient;

    public OrderService(
            OrderRepository orderRepository,
            VendorOrderRepository vendorOrderRepository,
            OrderItemRepository orderItemRepository,
            CartClient cartClient,
            UserClient userClient,
            ProductClient productClient,
            VendorClient vendorClient,
            InventoryClient inventoryClient,
            PaymentClient paymentClient,
            NotificationClient notificationClient) {
        this.orderRepository = orderRepository;
        this.vendorOrderRepository = vendorOrderRepository;
        this.orderItemRepository = orderItemRepository;
        this.cartClient = cartClient;
        this.userClient = userClient;
        this.productClient = productClient;
        this.vendorClient = vendorClient;
        this.inventoryClient = inventoryClient;
        this.paymentClient = paymentClient;
        this.notificationClient = notificationClient;
    }

    @Transactional
    public OrderResponse checkout(Long customerId, String idempotencyKey, CheckoutRequest request) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Idempotency-Key header is required");
        }

        Optional<Order> existingOrder = orderRepository.findByCustomerIdAndIdempotencyKey(customerId, idempotencyKey);
        if (existingOrder.isPresent()) {
            return toOrderResponse(existingOrder.get(), null);
        }

        CartClient.CartDto cart = fetchCartOrThrow(customerId);
        if (cart.items() == null || cart.items().isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Cannot checkout with an empty cart");
        }

        UserClient.AddressDto address = fetchAddressOrThrow(customerId, request.addressId());
        String addressSnapshot = formatAddressSnapshot(address);

        List<Long> productIds = cart.items().stream()
                .map(CartClient.CartItemDto::productId)
                .distinct()
                .toList();
        Map<Long, ProductClient.ProductDto> productMap = fetchValidatedProducts(productIds);

        // Group cart items by authoritative vendorId from Product Service
        Map<Long, List<CartClient.CartItemDto>> byVendor = new LinkedHashMap<>();
        for (CartClient.CartItemDto item : cart.items()) {
            ProductClient.ProductDto prod = productMap.get(item.productId());
            if (prod == null || !prod.purchasable()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Product " + item.productId() + " is unavailable");
            }
            byVendor.computeIfAbsent(prod.vendorId(), k -> new ArrayList<>()).add(item);
        }

        Order order = new Order();
        order.setCustomerId(customerId);
        order.setIdempotencyKey(idempotencyKey);
        order.setOrderNumber("ORD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        order.setShippingAddressSnapshot(addressSnapshot);
        order.setStatus(OrderStatus.PENDING_PAYMENT);
        order.setTotalAmount(BigDecimal.ZERO);
        order = orderRepository.save(order);

        BigDecimal parentTotal = BigDecimal.ZERO;
        List<VendorOrderResponse> suborderResponses = new ArrayList<>();
        List<InventoryClient.ReserveItem> reserveItems = new ArrayList<>();

        for (Map.Entry<Long, List<CartClient.CartItemDto>> entry : byVendor.entrySet()) {
            Long vendorId = entry.getKey();
            VendorClient.VendorDto vendor = fetchApprovedVendorOrThrow(vendorId);

            BigDecimal subtotal = BigDecimal.ZERO;
            for (CartClient.CartItemDto ci : entry.getValue()) {
                ProductClient.ProductDto p = productMap.get(ci.productId());
                subtotal = subtotal.add(p.price().multiply(BigDecimal.valueOf(ci.quantity())));
                reserveItems.add(new InventoryClient.ReserveItem(ci.productId(), ci.quantity()));
            }

            BigDecimal commissionRate = vendor.commissionRate();
            BigDecimal commission = subtotal
                    .multiply(commissionRate)
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            BigDecimal vendorPayable = subtotal.subtract(commission);

            VendorOrder vo = new VendorOrder();
            vo.setOrder(order);
            vo.setVendorId(vendorId);
            vo.setSubtotal(subtotal);
            vo.setCommissionRate(commissionRate);
            vo.setCommission(commission);
            vo.setVendorPayable(vendorPayable);
            vo.setStatus(OrderStatus.PENDING_PAYMENT);
            vo = vendorOrderRepository.save(vo);

            List<OrderItemResponse> itemDtos = new ArrayList<>();
            for (CartClient.CartItemDto ci : entry.getValue()) {
                ProductClient.ProductDto p = productMap.get(ci.productId());
                OrderItem oi = new OrderItem();
                oi.setVendorOrder(vo);
                oi.setProductId(p.id());
                oi.setVendorId(vendorId);
                oi.setProductNameSnapshot(p.name());
                oi.setSkuSnapshot(p.sku());
                oi.setUnitPrice(p.price());
                oi.setQuantity(ci.quantity());
                oi = orderItemRepository.save(oi);
                itemDtos.add(OrderItemResponse.from(oi));
            }

            parentTotal = parentTotal.add(subtotal);
            suborderResponses.add(VendorOrderResponse.from(vo, itemDtos));
        }

        order.setTotalAmount(parentTotal);
        order = orderRepository.save(order);

        // Step A: Reserve inventory atomically
        try {
            inventoryClient.reserveStock(new InventoryClient.ReserveRequest(order.getId(), reserveItems));
        } catch (FeignException.Conflict ex) {
            throw new ApiException(HttpStatus.CONFLICT, "Insufficient stock for one or more items");
        } catch (FeignException ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Failed to reserve stock in inventory-service");
        }

        // Step B: Initiate payment; compensate inventory if payment-service fails
        PaymentClient.PaymentInitDto paymentInit;
        try {
            paymentInit = paymentClient.createPaymentOrder(new PaymentClient.CreatePaymentRequest(
                    order.getId(), customerId, parentTotal, request.paymentMethod(), idempotencyKey));
        } catch (FeignException ex) {
            safeReleaseInventory(order.getId());
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Failed to initiate payment in payment-service");
        }

        return OrderResponse.from(order, suborderResponses, paymentInit);
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> getMyOrders(Long customerId, Pageable pageable) {
        return orderRepository.findByCustomerIdOrderByCreatedAtDesc(customerId, pageable)
                .map(o -> toOrderResponse(o, null));
    }

    @Transactional(readOnly = true)
    public OrderResponse getMyOrderById(Long customerId, Long orderId) {
        Order order = orderRepository.findByIdAndCustomerId(orderId, customerId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found"));
        return toOrderResponse(order, null);
    }

    @Transactional(readOnly = true)
    public VendorOrderResponse getMySuborder(Long customerId, Long orderId, Long vendorOrderId) {
        VendorOrder vo = vendorOrderRepository.findByIdAndOrderIdAndOrderCustomerId(vendorOrderId, orderId, customerId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Vendor suborder not found"));
        return toVendorOrderResponse(vo);
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> listAllOrdersAdmin(OrderStatus status, Pageable pageable) {
        Page<Order> page = (status != null)
                ? orderRepository.findByStatusOrderByCreatedAtDesc(status, pageable)
                : orderRepository.findAll(pageable);
        return page.map(o -> toOrderResponse(o, null));
    }

    @Transactional(readOnly = true)
    public Page<VendorOrderResponse> getVendorSuborders(Long authUserId, OrderStatus status, Pageable pageable) {
        Long vendorId = resolveVendorIdByAuthUser(authUserId);
        Page<VendorOrder> page = (status != null)
                ? vendorOrderRepository.findByVendorIdAndStatusOrderByCreatedAtDesc(vendorId, status, pageable)
                : vendorOrderRepository.findByVendorIdOrderByCreatedAtDesc(vendorId, pageable);
        return page.map(this::toVendorOrderResponse);
    }

    @Transactional
    public VendorOrderResponse updateVendorSuborderStatus(Long authUserId, Long vendorOrderId, OrderStatus nextStatus) {
        Long vendorId = resolveVendorIdByAuthUser(authUserId);
        VendorOrder vo = vendorOrderRepository.findByIdAndVendorId(vendorOrderId, vendorId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Suborder not found for this vendor"));

        validateVendorFulfillmentTransition(vo.getStatus(), nextStatus);
        vo.setStatus(nextStatus);
        vo = vendorOrderRepository.save(vo);

        recomputeParentStatus(vo.getOrder());
        sendNotificationSafely(
                vo.getOrder().getCustomerId(),
                "ORDER_" + nextStatus.name(),
                "Order " + vo.getOrder().getOrderNumber() + " update: " + nextStatus.name(),
                "Items from vendor #" + vendorId + " in order " + vo.getOrder().getOrderNumber()
                        + " are now " + nextStatus.name() + "."
        );
        return toVendorOrderResponse(vo);
    }

    @Transactional(readOnly = true)
    public VendorEarningsResponse getVendorEarnings(Long authUserId) {
        Long vendorId = resolveVendorIdByAuthUser(authUserId);
        List<VendorOrder> eligible = vendorOrderRepository.findByVendorId(vendorId).stream()
                .filter(vo -> vo.getStatus() != OrderStatus.PENDING_PAYMENT
                        && vo.getStatus() != OrderStatus.CANCELLED
                        && vo.getStatus() != OrderStatus.REFUNDED)
                .toList();

        BigDecimal gross = eligible.stream().map(VendorOrder::getSubtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal comm = eligible.stream().map(VendorOrder::getCommission).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal net = eligible.stream().map(VendorOrder::getVendorPayable).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new VendorEarningsResponse(eligible.size(), gross, comm, net);
    }

    @Transactional
    public OrderResponse cancelOrder(Long customerId, Long orderId) {
        Order order = orderRepository.findByIdAndCustomerId(orderId, customerId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found"));

        List<VendorOrder> suborders = vendorOrderRepository.findByOrderIdOrderByIdAsc(order.getId());
        for (VendorOrder vo : suborders) {
            if (vo.getStatus() == OrderStatus.SHIPPED || vo.getStatus() == OrderStatus.DELIVERED) {
                throw new ApiException(HttpStatus.CONFLICT, "Cannot cancel order after shipment");
            }
        }

        if (order.getStatus() == OrderStatus.PENDING_PAYMENT) {
            order.setStatus(OrderStatus.CANCELLED);
            suborders.forEach(vo -> vo.setStatus(OrderStatus.CANCELLED));
            vendorOrderRepository.saveAll(suborders);
            orderRepository.save(order);
            safeReleaseInventory(order.getId());
        } else if (order.getStatus() == OrderStatus.CONFIRMED || order.getStatus() == OrderStatus.PROCESSING) {
            order.setStatus(OrderStatus.REFUND_PENDING);
            suborders.forEach(vo -> vo.setStatus(OrderStatus.REFUND_PENDING));
            vendorOrderRepository.saveAll(suborders);
            orderRepository.save(order);
            triggerPaymentRefund(order.getId(), order.getTotalAmount(), "Customer cancelled order");
        } else {
            throw new ApiException(HttpStatus.CONFLICT, "Order cannot be cancelled in status: " + order.getStatus());
        }
        return toOrderResponse(order, null);
    }

    @Transactional
    public void handlePaymentOutcome(Long orderId, String outcome) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found"));
        List<VendorOrder> suborders = vendorOrderRepository.findByOrderIdOrderByIdAsc(orderId);

        if ("SUCCESS".equalsIgnoreCase(outcome)) {
            if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
                return; // Idempotent guard
            }
            order.setStatus(OrderStatus.CONFIRMED);
            suborders.forEach(vo -> vo.setStatus(OrderStatus.CONFIRMED));
            vendorOrderRepository.saveAll(suborders);
            orderRepository.save(order);

            inventoryClient.confirmReservations(new InventoryClient.OrderActionRequest(orderId));
            safeClearCart(order.getCustomerId());
            sendNotificationSafely(
                    order.getCustomerId(),
                    "ORDER_CONFIRMED",
                    "Order " + order.getOrderNumber() + " confirmed",
                    "Your order " + order.getOrderNumber() + " is confirmed and queued for fulfillment."
            );
        } else if ("FAILED".equalsIgnoreCase(outcome)) {
            if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
                return;
            }
            order.setStatus(OrderStatus.CANCELLED);
            suborders.forEach(vo -> vo.setStatus(OrderStatus.CANCELLED));
            vendorOrderRepository.saveAll(suborders);
            orderRepository.save(order);
            safeReleaseInventory(orderId);
            sendNotificationSafely(
                    order.getCustomerId(),
                    "ORDER_CANCELLED",
                    "Order " + order.getOrderNumber() + " cancelled",
                    "Your order " + order.getOrderNumber() + " was cancelled because payment failed."
            );
        } else if ("REFUNDED".equalsIgnoreCase(outcome)) {
            order.setStatus(OrderStatus.REFUNDED);
            suborders.stream()
                    .filter(vo -> vo.getStatus() == OrderStatus.REFUND_PENDING)
                    .forEach(vo -> vo.setStatus(OrderStatus.REFUNDED));
            vendorOrderRepository.saveAll(suborders);
            orderRepository.save(order);
            sendNotificationSafely(
                    order.getCustomerId(),
                    "ORDER_REFUNDED",
                    "Order " + order.getOrderNumber() + " refunded",
                    "Your refund for order " + order.getOrderNumber() + " has been processed."
            );
        }
    }

    @Transactional(readOnly = true)
    public OrderItemVerificationResponse verifyOrderItemForReview(Long customerId, Long orderItemId) {
        OrderItem item = orderItemRepository.findByIdAndVendorOrderOrderCustomerId(orderItemId, customerId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Purchased order item not found"));
        OrderStatus subStatus = item.getVendorOrder().getStatus();
        return new OrderItemVerificationResponse(
                item.getId(), item.getProductId(), customerId, subStatus, subStatus == OrderStatus.DELIVERED);
    }

    // --- Shared Private Helpers ---

    private void sendNotificationSafely(Long userId, String type, String subject, String message) {
        try {
            notificationClient.sendNotification(
                    new NotificationClient.NotificationRequest(userId, type, subject, message, true));
        } catch (Exception ignored) {
            // Notification delivery is best-effort and must not fail order transitions.
        }
    }

    private void recomputeParentStatus(Order order) {
        List<VendorOrder> subs = vendorOrderRepository.findByOrderIdOrderByIdAsc(order.getId());
        long total = subs.size();
        long delivered = subs.stream().filter(s -> s.getStatus() == OrderStatus.DELIVERED).count();
        long shippedOrDelivered = subs.stream()
                .filter(s -> s.getStatus() == OrderStatus.SHIPPED || s.getStatus() == OrderStatus.DELIVERED)
                .count();
        long processing = subs.stream().filter(s -> s.getStatus() == OrderStatus.PROCESSING).count();

        if (delivered == total) {
            order.setStatus(OrderStatus.DELIVERED);
        } else if (delivered > 0) {
            order.setStatus(OrderStatus.PARTIALLY_DELIVERED);
        } else if (shippedOrDelivered == total) {
            order.setStatus(OrderStatus.SHIPPED);
        } else if (shippedOrDelivered > 0) {
            order.setStatus(OrderStatus.PARTIALLY_SHIPPED);
        } else if (processing > 0) {
            order.setStatus(OrderStatus.PROCESSING);
        }
        orderRepository.save(order);
    }

    private void validateVendorFulfillmentTransition(OrderStatus current, OrderStatus next) {
        boolean valid = (current == OrderStatus.CONFIRMED && next == OrderStatus.PROCESSING)
                || (current == OrderStatus.PROCESSING && next == OrderStatus.SHIPPED)
                || (current == OrderStatus.SHIPPED && next == OrderStatus.DELIVERED);
        if (!valid) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Invalid status transition from " + current + " to " + next);
        }
    }

    private OrderResponse toOrderResponse(Order order, PaymentClient.PaymentInitDto payment) {
        List<VendorOrderResponse> subs = vendorOrderRepository.findByOrderIdOrderByIdAsc(order.getId())
                .stream()
                .map(this::toVendorOrderResponse)
                .toList();
        return OrderResponse.from(order, subs, payment);
    }

    private VendorOrderResponse toVendorOrderResponse(VendorOrder vo) {
        List<OrderItemResponse> items = orderItemRepository.findByVendorOrderIdOrderByIdAsc(vo.getId())
                .stream()
                .map(OrderItemResponse::from)
                .toList();
        return VendorOrderResponse.from(vo, items);
    }

    private CartClient.CartDto fetchCartOrThrow(Long customerId) {
        try {
            return cartClient.getCustomerCart(customerId);
        } catch (FeignException ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Unable to read cart from cart-service");
        }
    }

    private UserClient.AddressDto fetchAddressOrThrow(Long customerId, Long addressId) {
        try {
            return userClient.getAddressForCheckout(customerId, addressId);
        } catch (FeignException.NotFound ex) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Delivery address not found");
        } catch (FeignException ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Unable to validate address with user-service");
        }
    }

    private Map<Long, ProductClient.ProductDto> fetchValidatedProducts(List<Long> productIds) {
        try {
            return productClient.batchValidate(new ProductClient.BatchRequest(productIds))
                    .stream()
                    .collect(Collectors.toMap(ProductClient.ProductDto::id, Function.identity(), (a, b) -> a));
        } catch (FeignException ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Unable to validate products with product-service");
        }
    }

    private VendorClient.VendorDto fetchApprovedVendorOrThrow(Long vendorId) {
        try {
            VendorClient.VendorDto v = vendorClient.getByVendorId(vendorId);
            if (!"APPROVED".equalsIgnoreCase(v.status())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Vendor " + vendorId + " is not active");
            }
            return v;
        } catch (FeignException ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Unable to verify vendor with vendor-service");
        }
    }

    private Long resolveVendorIdByAuthUser(Long authUserId) {
        try {
            return vendorClient.getByAuthUserId(authUserId).id();
        } catch (FeignException.NotFound ex) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Vendor profile not found");
        } catch (FeignException ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Unable to contact vendor-service");
        }
    }

    private void safeReleaseInventory(Long orderId) {
        try {
            inventoryClient.releaseReservations(new InventoryClient.OrderActionRequest(orderId));
        } catch (Exception ignored) {
        }
    }

    private void safeClearCart(Long customerId) {
        try {
            cartClient.clearCustomerCart(customerId);
        } catch (Exception ignored) {
        }
    }

    private void triggerPaymentRefund(Long orderId, BigDecimal amount, String reason) {
        try {
            paymentClient.triggerRefund(orderId, new PaymentClient.RefundRequest(amount, reason));
        } catch (FeignException ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Failed to initiate refund in payment-service");
        }
    }

    private String formatAddressSnapshot(UserClient.AddressDto a) {
        StringBuilder sb = new StringBuilder(a.line1());
        if (a.line2() != null && !a.line2().isBlank()) {
            sb.append(", ").append(a.line2());
        }
        sb.append(", ").append(a.city())
                .append(", ").append(a.state())
                .append(" ").append(a.postalCode())
                .append(", ").append(a.country());
        return sb.toString();
    }
}