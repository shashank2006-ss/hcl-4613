package com.ecommerce.userservice.service;

import com.ecommerce.userservice.dto.request.AddressRequest;
import com.ecommerce.userservice.dto.response.AddressResponse;
import com.ecommerce.userservice.entity.Address;
import com.ecommerce.userservice.entity.UserProfile;
import com.ecommerce.userservice.repository.AddressRepository;
import com.ecommerce.userservice.repository.UserProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserProfileServiceTest {

    @Mock private UserProfileRepository profileRepository;
    @Mock private AddressRepository addressRepository;

    private UserProfileService service;

    @BeforeEach
    void setUp() {
        service = new UserProfileService(profileRepository, addressRepository);
    }

    @Test
    void listMyAddressesReturnsEmptyWhenProfileNotYetCreated() {
        when(profileRepository.findByAuthUserId(55L)).thenReturn(Optional.empty());
        List<AddressResponse> addresses = service.listMyAddresses(55L);
        assertTrue(addresses.isEmpty());
    }

    @Test
    void createAddressAutoProvisionsDefaultProfileForPhoneOrGoogleUsers() {
        when(profileRepository.findByAuthUserId(77L)).thenReturn(Optional.empty());
        when(profileRepository.save(any(UserProfile.class))).thenAnswer(inv -> {
            UserProfile p = inv.getArgument(0);
            p.setId(10L);
            return p;
        });
        when(addressRepository.findByUserIdOrderByIsDefaultDescIdDesc(10L)).thenReturn(List.of());
        when(addressRepository.save(any(Address.class))).thenAnswer(inv -> {
            Address a = inv.getArgument(0);
            a.setId(20L);
            return a;
        });

        AddressResponse saved = service.createAddress(
                77L,
                new AddressRequest("221B Baker St", null, "Bengaluru", "KA", "560001", "IN", true)
        );
        assertEquals(20L, saved.id());
        assertEquals("Bengaluru", saved.city());
        assertTrue(saved.isDefault());
    }
}
