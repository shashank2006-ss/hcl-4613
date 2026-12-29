package com.ecommerce.notificationservice.service;

import com.ecommerce.notificationservice.entity.DeliveryStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;

@Service
public class ExternalDispatchService {

    private static final Logger log = LoggerFactory.getLogger(ExternalDispatchService.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final String mailUsername;
    private final String mailPassword;
    private final String accountSid;
    private final String authToken;
    private final String fromNumber;
    private final HttpClient httpClient;

    public ExternalDispatchService(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            @Value("${spring.mail.username:}") String mailUsername,
            @Value("${spring.mail.password:}") String mailPassword,
            @Value("${app.sms.twilio.account-sid:}") String accountSid,
            @Value("${app.sms.twilio.auth-token:}") String authToken,
            @Value("${app.sms.twilio.from-number:}") String fromNumber) {
        this.mailSenderProvider = mailSenderProvider;
        this.mailUsername = mailUsername;
        this.mailPassword = mailPassword;
        this.accountSid = accountSid;
        this.authToken = authToken;
        this.fromNumber = fromNumber;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    public DeliveryStatus sendEmail(String toEmail, String subject, String body) {
        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (sender == null || isBlank(mailUsername) || isBlank(mailPassword) || isBlank(toEmail)) {
            return DeliveryStatus.SKIPPED;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(mailUsername.trim());
            message.setTo(toEmail.trim());
            message.setSubject(subject);
            message.setText(body);
            sender.send(message);
            log.info("Notification email sent to {} subject={}", toEmail, subject);
            return DeliveryStatus.SENT;
        } catch (Exception ex) {
            log.error("Notification email failed for {}: {}", toEmail, ex.getMessage());
            return DeliveryStatus.FAILED;
        }
    }

    public DeliveryStatus sendSms(String toPhone, String subject, String messageText) {
        if (isBlank(accountSid) || isBlank(authToken) || isBlank(fromNumber) || isBlank(toPhone)) {
            return DeliveryStatus.SKIPPED;
        }
        String form = "To=" + encode(toPhone.trim())
                + "&From=" + encode(fromNumber.trim())
                + "&Body=" + encode("MarketHub - " + subject + ": " + messageText);

        String basicAuth = Base64.getEncoder()
                .encodeToString((accountSid.trim() + ":" + authToken.trim()).getBytes(StandardCharsets.UTF_8));

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.twilio.com/2010-04-01/Accounts/" + accountSid.trim() + "/Messages.json"))
                    .timeout(Duration.ofSeconds(10))
                    .header("Authorization", "Basic " + basicAuth)
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(form))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 400) {
                log.error("Notification SMS failed ({}) for {}: {}", response.statusCode(), toPhone, response.body());
                return DeliveryStatus.FAILED;
            }
            log.info("Notification SMS sent to {} subject={}", toPhone, subject);
            return DeliveryStatus.SENT;
        } catch (Exception ex) {
            log.error("Notification SMS error for {}: {}", toPhone, ex.getMessage());
            return DeliveryStatus.FAILED;
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
