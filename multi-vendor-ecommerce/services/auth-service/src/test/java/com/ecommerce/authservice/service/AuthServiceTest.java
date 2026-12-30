package com.ecommerce.authservice.service;

import com.ecommerce.authservice.dto.request.PhoneOtpSendRequest;
import com.ecommerce.authservice.dto.request.PhoneOtpVerifyRequest;
import com.ecommerce.authservice.dto.request.RegisterRequest;
import com.ecommerce.authservice.dto.request.VerifyOtpRequest;
import com.ecommerce.authservice.dto.response.AuthResponse;
import com.ecommerce.authservice.dto.response.LoginResponse;
import com.ecommerce.authservice.entity.*;
import com.ecommerce.authservice.exception.ApiException;
import com.ecommerce.authservice.repository.RefreshTokenRepository;
import com.ecommerce.authservice.repository.RoleRepository;
import com.ecommerce.authservice.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private RefreshTokenRepository refreshTokenRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AuthenticationManager authenticationManager;
    @Mock private TokenService tokenService;
    @Mock private OtpService otpService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(
                userRepository,
                roleRepository,
                refreshTokenRepository,
                passwordEncoder,
                authenticationManager,
                tokenService,
                otpService,
                true
        );
    }

    @Test
    void registerSendsEmailVerificationOtpOnFirstSignupThenVerifyIssuesTokens() {
        RegisterRequest req = new RegisterRequest("Asha", "Verma", "Asha@Example.com", "9876543210", "StrongPass@123");
        when(userRepository.findByEmail("asha@example.com")).thenReturn(Optional.empty());
        when(userRepository.findByPhoneNumber("+919876543210")).thenReturn(Optional.empty());
        Role role = new Role(RoleName.ROLE_CUSTOMER);
        when(roleRepository.findByName(RoleName.ROLE_CUSTOMER)).thenReturn(Optional.of(role));
        when(passwordEncoder.encode("StrongPass@123")).thenReturn("hashed");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            if (u.getId() == null) {
                u.setId(42L);
            }
            return u;
        });
        when(otpService.issueChallenge(any(User.class), eq(OtpPurpose.REGISTER)))
                .thenReturn(new OtpService.IssuedChallenge("email-chal-1", OtpPurpose.REGISTER, "asha@example.com", null));
        when(otpService.getOtpTtlSeconds()).thenReturn(300L);

        LoginResponse res = authService.register(req);

        assertTrue(res.otpRequired());
        assertEquals("REGISTER", res.purpose());
        assertEquals("asha@example.com", res.email());

        User savedUnverified = new User();
        savedUnverified.setId(42L);
        savedUnverified.setEmail("asha@example.com");
        savedUnverified.setEmailVerified(false);
        savedUnverified.setStatus(UserStatus.ACTIVE);
        when(otpService.verifyChallenge("email-chal-1", "654321"))
                .thenReturn(new OtpService.VerifiedChallenge(savedUnverified, OtpPurpose.REGISTER));
        when(tokenService.issueTokens(savedUnverified)).thenReturn(
                new AuthResponse("acc", "ref", "Bearer", 900, 42L, "asha@example.com", "+919876543210", List.of("ROLE_CUSTOMER"))
        );

        AuthResponse auth = authService.verifyOtp(new VerifyOtpRequest("email-chal-1", "654321"));
        assertTrue(savedUnverified.isEmailVerified());
        assertEquals(42L, auth.userId());
    }

    @Test
    void sendAndVerifyPhoneOtpCreatesCustomerOnFirstLogin() {
        when(userRepository.findByPhoneNumber("+919876543210")).thenReturn(Optional.empty());
        when(otpService.issuePhoneChallenge("+919876543210"))
                .thenReturn(new OtpService.IssuedPhoneChallenge("tok-1", "+919876543210", null));
        when(otpService.getOtpTtlSeconds()).thenReturn(300L);

        LoginResponse challenge = authService.sendPhoneLoginOtp(new PhoneOtpSendRequest("9876543210"));
        assertTrue(challenge.otpRequired());
        assertEquals("PHONE_LOGIN", challenge.purpose());
        assertEquals("+919876543210", challenge.phoneNumber());

        when(otpService.verifyPhoneChallenge("tok-1", "123456")).thenReturn("+919876543210");
        Role role = new Role(RoleName.ROLE_CUSTOMER);
        when(roleRepository.findByName(RoleName.ROLE_CUSTOMER)).thenReturn(Optional.of(role));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(99L);
            assertEquals(AuthProvider.PHONE, u.getAuthProvider());
            assertTrue(u.isPhoneVerified());
            return u;
        });
        when(tokenService.issueTokens(any(User.class))).thenReturn(
                new AuthResponse("acc", "ref", "Bearer", 900, 99L, null, "+919876543210", List.of("ROLE_CUSTOMER"))
        );

        AuthResponse auth = authService.verifyPhoneLoginOtp(new PhoneOtpVerifyRequest("tok-1", "123456"));
        assertEquals(99L, auth.userId());
        assertEquals("+919876543210", auth.phoneNumber());
    }

    @Test
    void suspendedPhoneUserCannotRequestOtp() {
        User suspended = new User();
        suspended.setPhoneNumber("+919876543210");
        suspended.setStatus(UserStatus.SUSPENDED);
        when(userRepository.findByPhoneNumber("+919876543210")).thenReturn(Optional.of(suspended));

        ApiException ex = assertThrows(
                ApiException.class,
                () -> authService.sendPhoneLoginOtp(new PhoneOtpSendRequest("9876543210"))
        );
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
        verifyNoInteractions(otpService);
    }
}
