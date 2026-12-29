package com.ecommerce.authservice.security;

import com.ecommerce.authservice.entity.User;
import com.ecommerce.authservice.entity.UserStatus;
import com.ecommerce.authservice.repository.UserRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String identifier) throws UsernameNotFoundException {
        String trimmed = identifier.trim();
        User user = (trimmed.contains("@")
                ? userRepository.findByEmail(trimmed.toLowerCase())
                : userRepository.findByPhoneNumber(PhoneNumberUtils.normalize(trimmed)))
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + identifier));

        List<SimpleGrantedAuthority> authorities = user.getRoles().stream()
                .map(role -> new SimpleGrantedAuthority(role.getName().name()))
                .toList();

        boolean enabled = user.getStatus() == UserStatus.ACTIVE;

        return org.springframework.security.core.userdetails.User.builder()
                .username(user.getDisplayIdentifier())
                .password(user.getPasswordHash() != null ? user.getPasswordHash() : "")
                .authorities(authorities)
                .disabled(!enabled)
                .build();
    }
}