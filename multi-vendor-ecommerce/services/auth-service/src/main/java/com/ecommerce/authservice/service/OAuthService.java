package com.ecommerce.authservice.service;

import com.ecommerce.authservice.dto.response.AuthResponse;
import com.ecommerce.authservice.entity.AuthProvider;
import com.ecommerce.authservice.entity.OAuthExchangeCode;
import com.ecommerce.authservice.entity.Role;
import com.ecommerce.authservice.entity.RoleName;
import com.ecommerce.authservice.entity.User;
import com.ecommerce.authservice.entity.UserStatus;
import com.ecommerce.authservice.exception.ApiException;
import com.ecommerce.authservice.repository.OAuthExchangeCodeRepository;
import com.ecommerce.authservice.repository.RoleRepository;
import com.ecommerce.authservice.repository.UserRepository;
import com.ecommerce.authservice.security.CryptoUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
public class OAuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final OAuthExchangeCodeRepository codeRepository;
    private final TokenService tokenService;

    public OAuthService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            OAuthExchangeCodeRepository codeRepository,
            TokenService tokenService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.codeRepository = codeRepository;
        this.tokenService = tokenService;
    }

    @Transactional
    public String createExchangeCode(String email, AuthProvider provider, String providerUserId) {
        String normalizedEmail = email.trim().toLowerCase();
        User user = userRepository.findByEmail(normalizedEmail)
                .map(existing -> {
                    if (existing.getStatus() != UserStatus.ACTIVE) {
                        throw new ApiException(HttpStatus.FORBIDDEN, "User account is suspended");
                    }
                    boolean dirty = false;
                    if (existing.getProviderUserId() == null && providerUserId != null) {
                        existing.setProviderUserId(providerUserId);
                        dirty = true;
                    }
                    if (!existing.isEmailVerified()) {
                        existing.setEmailVerified(true);
                        dirty = true;
                    }
                    return dirty ? userRepository.save(existing) : existing;
                })
                .orElseGet(() -> registerOAuthUser(normalizedEmail, provider, providerUserId));

        String rawCode = CryptoUtils.generateOpaqueToken();
        OAuthExchangeCode codeEntity = new OAuthExchangeCode();
        codeEntity.setUser(user);
        codeEntity.setCodeHash(CryptoUtils.sha256Hex(rawCode));
        codeEntity.setExpiresAt(Instant.now().plus(2, ChronoUnit.MINUTES));
        codeRepository.save(codeEntity);
        return rawCode;
    }

    @Transactional
    public AuthResponse exchangeCode(String rawCode) {
        OAuthExchangeCode entity = codeRepository.findByCodeHash(CryptoUtils.sha256Hex(rawCode))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid OAuth exchange code"));

        if (!entity.isValid()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "OAuth exchange code is expired or already used");
        }

        User user = entity.getUser();
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new ApiException(HttpStatus.FORBIDDEN, "User account is suspended");
        }

        entity.setConsumedAt(Instant.now());
        codeRepository.save(entity);
        return tokenService.issueTokens(user);
    }

    private User registerOAuthUser(String normalizedEmail, AuthProvider provider, String providerUserId) {
        Role customerRole = roleRepository.findByName(RoleName.ROLE_CUSTOMER)
                .orElseThrow(() -> new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Default role missing"));

        User created = new User();
        created.setEmail(normalizedEmail);
        created.setPasswordHash(null);
        created.setAuthProvider(provider);
        created.setProviderUserId(providerUserId);
        created.setEmailVerified(true);
        created.setStatus(UserStatus.ACTIVE);
        created.addRole(customerRole);
        return userRepository.save(created);
    }
}
