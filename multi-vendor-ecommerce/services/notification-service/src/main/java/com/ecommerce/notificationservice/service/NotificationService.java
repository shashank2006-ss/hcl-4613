package com.ecommerce.notificationservice.service;

import com.ecommerce.notificationservice.client.AuthClient;
import com.ecommerce.notificationservice.dto.request.SendNotificationRequest;
import com.ecommerce.notificationservice.dto.response.NotificationResponse;
import com.ecommerce.notificationservice.entity.DeliveryStatus;
import com.ecommerce.notificationservice.entity.Notification;
import com.ecommerce.notificationservice.entity.NotificationChannel;
import com.ecommerce.notificationservice.entity.NotificationLog;
import com.ecommerce.notificationservice.exception.ApiException;
import com.ecommerce.notificationservice.repository.NotificationLogRepository;
import com.ecommerce.notificationservice.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notificationRepository;
    private final NotificationLogRepository notificationLogRepository;
    private final AuthClient authClient;
    private final ExternalDispatchService externalDispatchService;

    @org.springframework.beans.factory.annotation.Autowired
    public NotificationService(
            NotificationRepository notificationRepository,
            NotificationLogRepository notificationLogRepository,
            AuthClient authClient,
            ExternalDispatchService externalDispatchService) {
        this(
                notificationRepository,
                notificationLogRepository,
                authClient,
                externalDispatchService,
                java.util.concurrent.Executors.newVirtualThreadPerTaskExecutor());
    }

    NotificationService(
            NotificationRepository notificationRepository,
            NotificationLogRepository notificationLogRepository,
            AuthClient authClient,
            ExternalDispatchService externalDispatchService,
            java.util.concurrent.Executor dispatchExecutor) {
        this.notificationRepository = notificationRepository;
        this.notificationLogRepository = notificationLogRepository;
        this.authClient = authClient;
        this.externalDispatchService = externalDispatchService;
        this.dispatchExecutor = dispatchExecutor;
    }

    private final java.util.concurrent.Executor dispatchExecutor;

    public NotificationResponse sendNotification(SendNotificationRequest request) {
        Notification notification = new Notification();
        notification.setUserId(request.userId());
        notification.setType(request.type().trim().toUpperCase());
        notification.setSubject(request.subject().trim());
        notification.setMessage(request.message().trim());

        Notification saved = notificationRepository.save(notification);
        recordDeliveryLog(saved, NotificationChannel.IN_APP, DeliveryStatus.SENT);

        // Dispatch SMTP/Twilio asynchronously after saving the in-app notification so payment/order callbacks stay fast.
        boolean sendEmail = request.sendEmail();
        java.util.concurrent.CompletableFuture.runAsync(
                () -> dispatchExternalChannels(saved, sendEmail),
                dispatchExecutor);

        return NotificationResponse.from(saved);
    }

    private void dispatchExternalChannels(Notification saved, boolean sendEmail) {
        try {
            AuthClient.UserContact contact = fetchContactSafely(saved.getUserId());
            if (sendEmail) {
                DeliveryStatus emailStatus = (contact != null && contact.email() != null)
                        ? externalDispatchService.sendEmail(contact.email(), saved.getSubject(), saved.getMessage())
                        : DeliveryStatus.SKIPPED;
                recordDeliveryLog(saved, NotificationChannel.EMAIL, emailStatus);
            }

            if (contact != null && contact.phoneNumber() != null) {
                DeliveryStatus smsStatus = externalDispatchService.sendSms(
                        contact.phoneNumber(),
                        saved.getSubject(),
                        saved.getMessage()
                );
                if (smsStatus != DeliveryStatus.SKIPPED) {
                    recordDeliveryLog(saved, NotificationChannel.SMS, smsStatus);
                }
            }
        } catch (Exception ex) {
            log.warn("Async external notification dispatch failed for notificationId={}: {}",
                    saved.getId(), ex.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public Page<NotificationResponse> getUserNotifications(Long userId, boolean unreadOnly, Pageable pageable) {
        Page<Notification> page = unreadOnly
                ? notificationRepository.findByUserIdAndReadAtIsNullOrderByCreatedAtDesc(userId, pageable)
                : notificationRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable);
        return page.map(NotificationResponse::from);
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(Long userId) {
        return notificationRepository.countByUserIdAndReadAtIsNull(userId);
    }

    @Transactional
    public NotificationResponse markAsRead(Long userId, Long notificationId) {
        Notification notification = notificationRepository.findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Notification not found"));

        if (notification.getReadAt() == null) {
            notification.setReadAt(Instant.now());
            notification = notificationRepository.save(notification);
        }
        return NotificationResponse.from(notification);
    }

    @Transactional
    public int markAllAsRead(Long userId) {
        return notificationRepository.markAllAsReadByUserId(userId, Instant.now());
    }

    private AuthClient.UserContact fetchContactSafely(Long userId) {
        try {
            return authClient.getUserContact(userId);
        } catch (Exception ex) {
            log.warn("Could not fetch user contact for notification userId={}: {}", userId, ex.getMessage());
            return null;
        }
    }

    private void recordDeliveryLog(Notification notification, NotificationChannel channel, DeliveryStatus status) {
        NotificationLog deliveryLog = new NotificationLog();
        deliveryLog.setNotification(notification);
        deliveryLog.setChannel(channel);
        deliveryLog.setDeliveryStatus(status);
        notificationLogRepository.save(deliveryLog);
    }
}
