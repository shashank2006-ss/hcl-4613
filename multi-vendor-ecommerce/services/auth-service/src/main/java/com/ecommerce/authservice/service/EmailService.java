package com.ecommerce.authservice.service;

import com.ecommerce.authservice.entity.OtpPurpose;
import com.ecommerce.authservice.exception.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final String mailUsername;
    private final String mailPassword;

    public EmailService(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            @Value("${spring.mail.username:}") String mailUsername,
            @Value("${spring.mail.password:}") String mailPassword) {
        this.mailSenderProvider = mailSenderProvider;
        this.mailUsername = mailUsername;
        this.mailPassword = mailPassword;
    }

    public boolean isSmtpConfigured() {
        return mailSenderProvider.getIfAvailable() != null
                && mailUsername != null && !mailUsername.isBlank()
                && mailPassword != null && !mailPassword.isBlank();
    }

    public void sendOtpEmail(String toEmail, String otp, OtpPurpose purpose, long ttlMinutes) {
        if (!isSmtpConfigured()) {
            throw new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Real email delivery is not configured yet. Set MAIL_USERNAME and MAIL_PASSWORD (Gmail App Password) in .env."
            );
        }

        String subject = switch (purpose) {
            case REGISTER -> "Verify Your MarketHub Email";
            case LOGIN, PHONE_LOGIN -> "Your MarketHub Login OTP";
            case PASSWORD_RESET -> "Your MarketHub Password Reset Code";
        };

        String action = switch (purpose) {
            case REGISTER -> "verify your email and activate your account";
            case LOGIN, PHONE_LOGIN -> "sign in to your account";
            case PASSWORD_RESET -> "reset your password";
        };

        String body = """
                Hello,

                Use this 6-digit verification code to %s:

                %s

                This code expires in %d minutes. If you did not request this, you can safely ignore this email.
                """.formatted(action, otp, ttlMinutes);

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(mailUsername.trim());
            message.setTo(toEmail);
            message.setSubject(subject);
            message.setText(body);
            mailSenderProvider.getIfAvailable().send(message);
            log.info("OTP email sent via SMTP to {} purpose={}", toEmail, purpose);
        } catch (Exception ex) {
            log.error("SMTP delivery failed for {}: {}", toEmail, ex.getMessage());
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Failed to send email: " + ex.getMessage());
        }
    }
}
