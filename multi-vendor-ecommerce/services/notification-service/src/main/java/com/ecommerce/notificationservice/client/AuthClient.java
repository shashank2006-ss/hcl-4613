package com.ecommerce.notificationservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "AUTH-SERVICE")
public interface AuthClient {

    @GetMapping("/internal/auth/users/{authUserId}/contact")
    UserContact getUserContact(@PathVariable("authUserId") Long authUserId);

    record UserContact(Long id, String email, String phoneNumber) {
    }
}
