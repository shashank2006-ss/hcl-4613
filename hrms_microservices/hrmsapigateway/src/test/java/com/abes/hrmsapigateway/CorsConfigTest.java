package com.abes.hrmsapigateway;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.abes.hrmsapigateway.config.CorsConfig;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.filter.CorsFilter;

class CorsConfigTest {

    private final CorsFilter corsFilter = new CorsConfig()
            .corsFilter(List.of("http://localhost:5173", "http://3.25.78.128"));

    @Test
    void allowsConfiguredDeployedOriginOnPostAndPreflight() throws Exception {
        MockHttpServletRequest preflight = new MockHttpServletRequest("OPTIONS", "/api/payroll/structure");
        preflight.addHeader("Origin", "http://3.25.78.128");
        preflight.addHeader("Access-Control-Request-Method", "POST");
        preflight.addHeader("Access-Control-Request-Headers", "Authorization, Content-Type");
        MockHttpServletResponse preflightResponse = new MockHttpServletResponse();

        corsFilter.doFilter(preflight, preflightResponse, new MockFilterChain());

        assertEquals(200, preflightResponse.getStatus());
        assertEquals("http://3.25.78.128", preflightResponse.getHeader("Access-Control-Allow-Origin"));

        MockHttpServletRequest post = new MockHttpServletRequest("POST", "/api/payroll/structure");
        post.addHeader("Origin", "http://3.25.78.128");
        MockHttpServletResponse postResponse = new MockHttpServletResponse();

        corsFilter.doFilter(post, postResponse, new MockFilterChain());

        assertEquals(200, postResponse.getStatus());
        assertEquals("http://3.25.78.128", postResponse.getHeader("Access-Control-Allow-Origin"));
    }

    @Test
    void rejectsUntrustedOrigin() throws Exception {
        MockHttpServletRequest post = new MockHttpServletRequest("POST", "/api/payroll/structure");
        post.addHeader("Origin", "http://untrusted.example.com");
        MockHttpServletResponse postResponse = new MockHttpServletResponse();

        corsFilter.doFilter(post, postResponse, new MockFilterChain());

        assertEquals(403, postResponse.getStatus());
        assertNull(postResponse.getHeader("Access-Control-Allow-Origin"));
    }
}
