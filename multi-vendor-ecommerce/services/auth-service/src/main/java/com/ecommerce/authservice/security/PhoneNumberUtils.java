package com.ecommerce.authservice.security;

import com.ecommerce.authservice.exception.ApiException;
import org.springframework.http.HttpStatus;

public final class PhoneNumberUtils {

    private PhoneNumberUtils() {
    }

    public static String normalize(String rawPhone) {
        if (rawPhone == null || rawPhone.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Phone number is required");
        }
        String compact = rawPhone.trim().replaceAll("[\\s\\-()]", "");
        if (compact.startsWith("+")) {
            String digits = compact.substring(1);
            if (!digits.matches("\\d{8,15}")) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Enter a valid phone number with country code (e.g. +919876543210)");
            }
            return "+" + digits;
        }
        if (compact.matches("0\\d{10}")) {
            return "+91" + compact.substring(1);
        }
        if (compact.matches("\\d{10}")) {
            return "+91" + compact;
        }
        if (compact.matches("91\\d{10}")) {
            return "+" + compact;
        }
        throw new ApiException(HttpStatus.BAD_REQUEST, "Enter a valid 10-digit mobile number or +country code format");
    }
}
