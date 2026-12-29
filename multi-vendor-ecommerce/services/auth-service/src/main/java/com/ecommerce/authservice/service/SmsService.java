package com.ecommerce.authservice.service;

import com.ecommerce.authservice.exception.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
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
public class SmsService {

    private static final Logger log = LoggerFactory.getLogger(SmsService.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final String accountSid;
    private final String authToken;
    private final String fromNumber;
    private final HttpClient httpClient;

    public SmsService(
            @Value("${app.sms.twilio.account-sid:}") String accountSid,
            @Value("${app.sms.twilio.auth-token:}") String authToken,
            @Value("${app.sms.twilio.from-number:}") String fromNumber) {
        this.accountSid = accountSid;
        this.authToken = authToken;
        this.fromNumber = fromNumber;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    public boolean isSmsConfigured() {
        return accountSid != null && !accountSid.isBlank()
                && authToken != null && !authToken.isBlank()
                && fromNumber != null && !fromNumber.isBlank();
    }

    public void sendOtpSms(String phoneNumber, String otp, long ttlMinutes) {
        if (!isSmsConfigured()) {
            throw new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Real SMS delivery is not configured yet. Set TWILIO_ACCOUNT_SID, TWILIO_AUTH_TOKEN, and TWILIO_FROM_NUMBER in .env."
            );
        }

        String text = "Your MarketHub verification OTP is " + otp + ". Valid for " + ttlMinutes + " minutes.";
        String form = "To=" + encode(phoneNumber)
                + "&From=" + encode(fromNumber.trim())
                + "&Body=" + encode(text);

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
                String providerDetail = extractTwilioMessage(response.body());
                log.error("Twilio SMS failed with status {} for {}: {}", response.statusCode(), phoneNumber, providerDetail);
                throw new ApiException(
                        HttpStatus.BAD_GATEWAY,
                        "SMS delivery failed (" + response.statusCode() + "): " + providerDetail
                );
            }
            log.info("SMS OTP dispatched via Twilio to {}", phoneNumber);
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("SMS delivery error for {}: {}", phoneNumber, ex.getMessage());
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Unable to reach SMS provider: " + ex.getMessage());
        }
    }

    private String extractTwilioMessage(String body) {
        if (body == null || body.isBlank()) {
            return "Unknown SMS provider error";
        }
        try {
            JsonNode node = MAPPER.readTree(body);
            if (node.hasNonNull("message")) {
                return node.get("message").asText();
            }
        } catch (Exception ignored) {
        }
        return body;
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
