package org.abes.hrmsdatabase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import org.abes.hrmsdatabase.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

class SecurityCorsTest {

    @Test
    void allowsConfiguredFrontendOrigins() throws Exception {
        SecurityConfig config = new SecurityConfig();
        var method = SecurityConfig.class.getDeclaredMethod("corsConfigurationSource", List.class);
        method.setAccessible(true);
        CorsConfigurationSource source = (CorsConfigurationSource) method.invoke(
                config, List.of("http://localhost:5173", "http://3.25.78.128"));

        CorsConfiguration cors = source.getCorsConfiguration(new MockHttpServletRequest("POST", "/v1/user/login"));
        assertEquals("http://3.25.78.128", cors.checkOrigin("http://3.25.78.128"));
        assertEquals("http://localhost:5173", cors.checkOrigin("http://localhost:5173"));
        assertNull(cors.checkOrigin("http://untrusted.example.com"));
    }
}
