package com.ecommerce.authservice.security;

import com.ecommerce.authservice.exception.ApiException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PhoneNumberUtilsTest {

    @Test
    void normalizesTenDigitIndianNumber() {
        assertEquals("+919876543210", PhoneNumberUtils.normalize("9876543210"));
        assertEquals("+919876543210", PhoneNumberUtils.normalize("09876543210"));
        assertEquals("+919876543210", PhoneNumberUtils.normalize("+91 98765-43210"));
        assertEquals("+919876543210", PhoneNumberUtils.normalize("919876543210"));
    }

    @Test
    void keepsInternationalE164() {
        assertEquals("+14155552671", PhoneNumberUtils.normalize("+1 (415) 555-2671"));
    }

    @Test
    void rejectsInvalidNumbers() {
        assertThrows(ApiException.class, () -> PhoneNumberUtils.normalize(""));
        assertThrows(ApiException.class, () -> PhoneNumberUtils.normalize("12345"));
        assertThrows(ApiException.class, () -> PhoneNumberUtils.normalize("abc9876543"));
    }
}
