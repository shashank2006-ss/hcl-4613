package com.ecommerce.notificationservice.service;

import com.ecommerce.notificationservice.client.AuthClient;
import com.ecommerce.notificationservice.dto.request.SendNotificationRequest;
import com.ecommerce.notificationservice.dto.response.NotificationResponse;
import com.ecommerce.notificationservice.entity.DeliveryStatus;
import com.ecommerce.notificationservice.entity.Notification;
import com.ecommerce.notificationservice.entity.NotificationChannel;
import com.ecommerce.notificationservice.entity.NotificationLog;
import com.ecommerce.notificationservice.repository.NotificationLogRepository;
import com.ecommerce.notificationservice.repository.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock private NotificationRepository notificationRepository;
    @Mock private NotificationLogRepository logRepository;
    @Mock private AuthClient authClient;
    @Mock private ExternalDispatchService dispatchService;

    private NotificationService service;

    @BeforeEach
    void setUp() {
        service = new NotificationService(
                notificationRepository,
                logRepository,
                authClient,
                dispatchService,
                Runnable::run);
    }

    @Test
    void dispatchesEmailAndSmsLogsUsingUserContact() {
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));
        when(authClient.getUserContact(7L)).thenReturn(new AuthClient.UserContact(7L, "buyer@example.com", "+919876543210"));
        when(dispatchService.sendEmail("buyer@example.com", "Order Confirmed", "Order #1 confirmed"))
                .thenReturn(DeliveryStatus.SENT);
        when(dispatchService.sendSms("+919876543210", "Order Confirmed", "Order #1 confirmed"))
                .thenReturn(DeliveryStatus.SENT);

        NotificationResponse resp = service.sendNotification(
                new SendNotificationRequest(7L, "ORDER_CONFIRMED", "Order Confirmed", "Order #1 confirmed", true)
        );

        assertEquals("ORDER_CONFIRMED", resp.type());

        ArgumentCaptor<NotificationLog> captor = ArgumentCaptor.forClass(NotificationLog.class);
        verify(logRepository, times(3)).save(captor.capture());
        List<NotificationLog> logs = captor.getAllValues();
        assertEquals(NotificationChannel.IN_APP, logs.get(0).getChannel());
        assertEquals(NotificationChannel.EMAIL, logs.get(1).getChannel());
        assertEquals(DeliveryStatus.SENT, logs.get(1).getDeliveryStatus());
        assertEquals(NotificationChannel.SMS, logs.get(2).getChannel());
        assertEquals(DeliveryStatus.SENT, logs.get(2).getDeliveryStatus());
    }
}
