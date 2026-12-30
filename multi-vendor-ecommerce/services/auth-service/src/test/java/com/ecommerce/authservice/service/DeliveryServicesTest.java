package com.ecommerce.authservice.service;

import com.ecommerce.authservice.entity.OtpPurpose;
import com.ecommerce.authservice.exception.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.mail.javamail.JavaMailSender;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DeliveryServicesTest {

    @Test
    void smsServiceRequiresRealTwilioCredentials() {
        SmsService smsService = new SmsService("", "", "", "");
        assertFalse(smsService.isSmsConfigured());
        assertFalse(smsService.isVerifyConfigured());
        ApiException ex = assertThrows(
                ApiException.class,
                () -> smsService.sendOtpSms("+919876543210", "123456", 5)
        );
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, ex.getStatus());
    }

    @Test
    @SuppressWarnings("unchecked")
    void emailServiceRequiresRealSmtpCredentials() {
        ObjectProvider<JavaMailSender> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(mock(JavaMailSender.class));

        EmailService emailService = new EmailService(provider, "user@gmail.com", "");
        assertFalse(emailService.isSmtpConfigured());
        ApiException ex = assertThrows(
                ApiException.class,
                () -> emailService.sendOtpEmail("to@example.com", "123456", OtpPurpose.PASSWORD_RESET, 5)
        );
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, ex.getStatus());
    }
}
