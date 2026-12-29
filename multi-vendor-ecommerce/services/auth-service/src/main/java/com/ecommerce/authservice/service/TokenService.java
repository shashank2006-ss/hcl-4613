package com.ecommerce.authservice.service;

import com.ecommerce.authservice.dto.response.AuthResponse;
import com.ecommerce.authservice.entity.RefreshToken;
import com.ecommerce.authservice.entity.User;
import com.ecommerce.authservice.repository.RefreshTokenRepository;
import com.ecommerce.authservice.security.CryptoUtils;
import com.ecommerce.authservice.security.JwtService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class TokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtService jwtService;

    public TokenService(RefreshTokenRepository refreshTokenRepository, JwtService jwtService) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse issueTokens(User user) {
        String accessToken = jwtService.generateAccessToken(user);
        String rawRefreshToken = CryptoUtils.generateOpaqueToken();

        RefreshToken refreshEntity = new RefreshToken();
        refreshEntity.setUser(user);
        refreshEntity.setTokenHash(CryptoUtils.sha256Hex(rawRefreshToken));
        refreshEntity.setExpiresAt(Instant.now().plusMillis(jwtService.getRefreshExpirationMs()));
        refreshTokenRepository.save(refreshEntity);

        List<String> roles = user.getRoles().stream()
                .map(role -> role.getName().name())
                .sorted()
                .toList();

        return new AuthResponse(
                accessToken,
                rawRefreshToken,
                "Bearer",
                jwtService.getAccessExpirationSeconds(),
                user.getId(),
                user.getEmail(),
                user.getPhoneNumber(),
                roles
        );
    }
}
