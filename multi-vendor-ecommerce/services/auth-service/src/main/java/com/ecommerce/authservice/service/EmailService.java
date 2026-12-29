package com.ecommerce.authservice.service;

import com.ecommerce.authservice.entity.OtpPurpose;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final String mailUsername;

    public EmailService(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            @Value("${spring.mail.username:}") String mailUsername) {
        this.mailSenderProvider = mailSenderProvider;
        this.mailUsername = mailUsername;
    }

    public void sendOtpEmail(String toEmail, String otp, OtpPurpose purpose, long ttlMinutes) {
        String subject = (purpose == OtpPurpose.LOGIN)
                ? "Your MarketHub Login Verification Code"
                : "Your MarketHub Password Reset Code";

        String action = (purpose == OtpPurpose.LOGIN)
                ? "complete your sign-in"
                : "reset your password";

        String body = """
                Hello,

                Use this 6-digit verification code to %s:

                %s

                This code expires in %d minutes. If you did not request this, you can safely ignore this email.
                """.formatted(action, otp, ttlMinutes);

        // Always log in local dev so OTP flows remain testable without Gmail credentials.
        log.info("[OTP EMAIL] to={} purpose={} code={}", toEmail, purpose, otp);

        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null || mailUsername == null || mailUsername.isBlank()) {
            return;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(mailUsername);
            message.setTo(toEmail);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
        } catch (Exception ex) {
            log.warn("SMTP delivery failed for {} (OTP logged above for dev): {}", toEmail, ex.getMessage());
        }
    }
}
