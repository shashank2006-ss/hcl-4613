package com.ecommerce.authservice.security;

import com.ecommerce.authservice.entity.AuthProvider;
import com.ecommerce.authservice.service.OAuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.util.Map;

@Component
public class OAuth2AuthenticationSuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    private final OAuthService oAuthService;
    private final CookieOAuth2AuthorizationRequestRepository authRequestRepository;
    private final String frontendRedirectUri;

    public OAuth2AuthenticationSuccessHandler(
            OAuthService oAuthService,
            CookieOAuth2AuthorizationRequestRepository authRequestRepository,
            @Value("${app.oauth2.frontend-redirect-uri:http://localhost:5173/oauth2/callback}") String frontendRedirectUri) {
        this.oAuthService = oAuthService;
        this.authRequestRepository = authRequestRepository;
        this.frontendRedirectUri = frontendRedirectUri;
    }

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication) throws IOException {
        OAuth2AuthenticationToken oauthToken = (OAuth2AuthenticationToken) authentication;
        String regId = oauthToken.getAuthorizedClientRegistrationId().toLowerCase();
        OAuth2User principal = oauthToken.getPrincipal();
        Map<String, Object> attrs = principal.getAttributes();

        AuthProvider provider = "github".equals(regId) ? AuthProvider.GITHUB : AuthProvider.GOOGLE;
        String providerUserId = extractProviderId(provider, attrs);
        String email = extractEmail(provider, attrs, providerUserId);

        String targetUrl;
        try {
            String exchangeCode = oAuthService.createExchangeCode(email, provider, providerUserId);
            targetUrl = UriComponentsBuilder.fromUriString(frontendRedirectUri)
                    .queryParam("code", exchangeCode)
                    .build()
                    .toUriString();
        } catch (Exception ex) {
            targetUrl = UriComponentsBuilder.fromUriString(frontendRedirectUri)
                    .queryParam("error", ex.getMessage())
                    .build()
                    .toUriString();
        }

        authRequestRepository.removeAuthorizationRequest(request, response);
        getRedirectStrategy().sendRedirect(request, response, targetUrl);
    }

    private String extractProviderId(AuthProvider provider, Map<String, Object> attrs) {
        Object id = (provider == AuthProvider.GITHUB) ? attrs.get("id") : attrs.get("sub");
        return id != null ? String.valueOf(id) : null;
    }

    private String extractEmail(AuthProvider provider, Map<String, Object> attrs, String providerUserId) {
        Object emailObj = attrs.get("email");
        if (emailObj != null && !String.valueOf(emailObj).isBlank()) {
            return String.valueOf(emailObj);
        }
        if (provider == AuthProvider.GITHUB) {
            Object login = attrs.get("login");
            String handle = (login != null) ? String.valueOf(login) : providerUserId;
            return handle + "@users.noreply.github.com";
        }
        throw new IllegalStateException("Email attribute missing from OAuth2 provider response");
    }
}
