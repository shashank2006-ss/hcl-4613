package com.ecommerce.paymentservice.service;

import com.ecommerce.paymentservice.client.NotificationClient;
import com.ecommerce.paymentservice.client.OrderClient;
import com.ecommerce.paymentservice.dto.request.CreatePaymentRequest;
import com.ecommerce.paymentservice.dto.request.RefundRequest;
import com.ecommerce.paymentservice.dto.request.VerifyPaymentRequest;
import com.ecommerce.paymentservice.dto.request.WebhookEventRequest;
import com.ecommerce.paymentservice.dto.response.PaymentInitResponse;
import com.ecommerce.paymentservice.dto.response.PaymentStatusResponse;
import com.ecommerce.paymentservice.dto.response.RefundResponse;
import com.ecommerce.paymentservice.entity.*;
import com.ecommerce.paymentservice.exception.ApiException;
import com.ecommerce.paymentservice.repository.PaymentRepository;
import com.ecommerce.paymentservice.repository.PaymentTransactionRepository;
import com.ecommerce.paymentservice.repository.RefundRepository;
import feign.FeignException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final PaymentTransactionRepository transactionRepository;
    private final RefundRepository refundRepository;
    private final OrderClient orderClient;
    private final NotificationClient notificationClient;
    private final ObjectMapper objectMapper;
    private final String keySecret;
    private final String webhookSecret;

    public PaymentService(
            PaymentRepository paymentRepository,
            PaymentTransactionRepository transactionRepository,
            RefundRepository refundRepository,
            OrderClient orderClient,
            NotificationClient notificationClient,
            ObjectMapper objectMapper,
            @Value("${app.payment.key-secret}") String keySecret,
            @Value("${app.payment.webhook-secret}") String webhookSecret) {
        this.paymentRepository = paymentRepository;
        this.transactionRepository = transactionRepository;
        this.refundRepository = refundRepository;
        this.orderClient = orderClient;
        this.notificationClient = notificationClient;
        this.objectMapper = objectMapper;
        this.keySecret = keySecret;
        this.webhookSecret = webhookSecret;
    }

    @Transactional
    public PaymentInitResponse createPaymentOrder(CreatePaymentRequest request) {
        return paymentRepository.findByIdempotencyKey(request.idempotencyKey())
                .map(PaymentInitResponse::from)
                .orElseGet(() -> {
                    Payment payment = new Payment();
                    payment.setOrderId(request.orderId());
                    payment.setCustomerId(request.customerId());
                    payment.setIdempotencyKey(request.idempotencyKey());
                    payment.setAmount(request.amount());
                    payment.setProvider(request.paymentMethod().trim().toUpperCase());
                    payment.setProviderOrderId("order_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14));
                    payment.setStatus(PaymentStatus.INITIATED);
                    return PaymentInitResponse.from(paymentRepository.save(payment));
                });
    }

    @Transactional
    public PaymentStatusResponse verifyClientPayment(Long customerId, VerifyPaymentRequest request) {
        Payment payment = paymentRepository.findByOrderId(request.orderId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payment record not found for order"));

        if (!payment.getCustomerId().equals(customerId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied to this payment");
        }
        if (!payment.getProviderOrderId().equals(request.providerOrderId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Provider order ID mismatch");
        }
        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            return PaymentStatusResponse.from(payment); // Idempotent retry
        }

        String payload = request.providerOrderId() + "|" + request.providerPaymentId();
        String expectedSignature = hmacSha256Hex(payload, keySecret);

        if (!constantTimeEquals(expectedSignature, request.signature())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid payment signature");
        }

        markPaymentSucceeded(payment, request.providerPaymentId(), "VERIFY-" + request.providerPaymentId(), "payment.verified");
        return PaymentStatusResponse.from(payment);
    }

    @Transactional
    public void processWebhook(String rawBody, String signatureHeader) {
        if (signatureHeader == null || signatureHeader.isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Missing webhook signature header");
        }

        String expectedSig = hmacSha256Hex(rawBody, webhookSecret);
        if (!constantTimeEquals(expectedSig, signatureHeader)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid webhook signature");
        }

        WebhookEventRequest event;
        try {
            event = objectMapper.readValue(rawBody, WebhookEventRequest.class);
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Malformed webhook JSON payload");
        }

        // Webhook idempotency: ignore already-processed event IDs
        if (transactionRepository.existsByProviderEventId(event.eventId())) {
            return;
        }

        Payment payment = paymentRepository.findByProviderOrderId(event.providerOrderId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payment not found for providerOrderId"));

        if ("payment.captured".equalsIgnoreCase(event.eventType())) {
            markPaymentSucceeded(payment, event.providerPaymentId(), event.eventId(), event.eventType());
        } else if ("payment.failed".equalsIgnoreCase(event.eventType())) {
            markPaymentFailed(payment, event.providerPaymentId(), event.eventId(), event.eventType());
        } else if ("refund.processed".equalsIgnoreCase(event.eventType())) {
            markPaymentRefunded(payment, event.providerPaymentId(), event.eventId(), event.eventType());
        }
    }

    @Transactional(readOnly = true)
    public PaymentStatusResponse getPaymentByOrderId(Long userId, boolean isAdmin, Long orderId) {
        Payment payment = paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payment not found for order"));
        if (!isAdmin && !payment.getCustomerId().equals(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied to this payment");
        }
        return PaymentStatusResponse.from(payment);
    }

    @Transactional
    public RefundResponse initiateRefund(Long paymentId, RefundRequest request) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payment not found"));
        return executeRefund(payment, request);
    }

    @Transactional
    public RefundResponse initiateRefundByOrderId(Long orderId, RefundRequest request) {
        Payment payment = paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payment not found for order"));
        return executeRefund(payment, request);
    }

    // --- Shared Private Helpers ---

    private RefundResponse executeRefund(Payment payment, RefundRequest request) {
        if (payment.getStatus() != PaymentStatus.SUCCESS) {
            throw new ApiException(HttpStatus.CONFLICT, "Only successful payments can be refunded");
        }
        BigDecimal refundAmount = (request.amount() != null) ? request.amount() : payment.getAmount();
        if (refundAmount.compareTo(payment.getAmount()) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Refund amount exceeds paid amount");
        }

        Refund refund = new Refund();
        refund.setPayment(payment);
        refund.setAmount(refundAmount);
        refund.setReason(request.reason().trim());
        refund.setStatus(RefundStatus.COMPLETED);
        refund = refundRepository.save(refund);

        payment.setStatus(PaymentStatus.REFUNDED);
        paymentRepository.save(payment);

        notifyOrderService(payment.getOrderId(), "REFUNDED");
        sendNotificationSafely(
                payment.getCustomerId(),
                "PAYMENT_REFUNDED",
                "Refund initiated for order #" + payment.getOrderId(),
                "A refund of " + refundAmount + " for order #" + payment.getOrderId() + " has been completed."
        );
        return RefundResponse.from(refund);
    }

    private void markPaymentSucceeded(Payment payment, String providerPaymentId, String eventId, String eventType) {
        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            return;
        }
        payment.setStatus(PaymentStatus.SUCCESS);
        paymentRepository.save(payment);
        saveTransaction(payment, providerPaymentId, eventId, eventType, "SUCCESS");
        notifyOrderService(payment.getOrderId(), "SUCCESS");
        sendNotificationSafely(
                payment.getCustomerId(),
                "PAYMENT_SUCCEEDED",
                "Payment successful for order #" + payment.getOrderId(),
                "We received your payment of " + payment.getAmount() + " for order #" + payment.getOrderId() + "."
        );
    }

    private void markPaymentFailed(Payment payment, String providerPaymentId, String eventId, String eventType) {
        if (payment.getStatus() == PaymentStatus.SUCCESS || payment.getStatus() == PaymentStatus.FAILED) {
            return;
        }
        payment.setStatus(PaymentStatus.FAILED);
        paymentRepository.save(payment);
        saveTransaction(payment, providerPaymentId, eventId, eventType, "FAILED");
        notifyOrderService(payment.getOrderId(), "FAILED");
        sendNotificationSafely(
                payment.getCustomerId(),
                "PAYMENT_FAILED",
                "Payment failed for order #" + payment.getOrderId(),
                "Your payment for order #" + payment.getOrderId() + " failed. Please try again."
        );
    }

    private void markPaymentRefunded(Payment payment, String providerPaymentId, String eventId, String eventType) {
        payment.setStatus(PaymentStatus.REFUNDED);
        paymentRepository.save(payment);
        saveTransaction(payment, providerPaymentId, eventId, eventType, "REFUNDED");
        notifyOrderService(payment.getOrderId(), "REFUNDED");
        sendNotificationSafely(
                payment.getCustomerId(),
                "PAYMENT_REFUNDED",
                "Payment refunded for order #" + payment.getOrderId(),
                "Your payment of " + payment.getAmount() + " for order #" + payment.getOrderId() + " was refunded."
        );
    }

    private void sendNotificationSafely(Long userId, String type, String subject, String message) {
        try {
            notificationClient.sendNotification(
                    new NotificationClient.NotificationRequest(userId, type, subject, message, true));
        } catch (Exception ignored) {
            // Notification delivery is best-effort and must not fail payment processing.
        }
    }

    private void saveTransaction(Payment payment, String providerPaymentId, String eventId, String eventType, String status) {
        PaymentTransaction tx = new PaymentTransaction();
        tx.setPayment(payment);
        tx.setProviderPaymentId(providerPaymentId);
        tx.setProviderEventId(eventId);
        tx.setEventType(eventType);
        tx.setStatus(status);
        transactionRepository.save(tx);
    }

    private void notifyOrderService(Long orderId, String outcome) {
        try {
            orderClient.notifyPaymentOutcome(orderId, new OrderClient.PaymentStatusCallback(outcome));
        } catch (FeignException ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Failed to update order payment status in order-service");
        }
    }

    private String hmacSha256Hex(String data, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] rawHmac = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(rawHmac);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to compute HMAC-SHA256", ex);
        }
    }

    private boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null) {
            return false;
        }
        return MessageDigest.isEqual(
                a.toLowerCase().getBytes(StandardCharsets.UTF_8),
                b.toLowerCase().getBytes(StandardCharsets.UTF_8)
        );
    }
}