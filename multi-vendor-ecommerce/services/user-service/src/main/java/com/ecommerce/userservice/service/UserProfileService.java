package com.ecommerce.userservice.service;

import com.ecommerce.userservice.dto.request.AddressRequest;
import com.ecommerce.userservice.dto.request.ProfileUpdateRequest;
import com.ecommerce.userservice.dto.response.AddressResponse;
import com.ecommerce.userservice.dto.response.UserProfileResponse;
import com.ecommerce.userservice.entity.Address;
import com.ecommerce.userservice.entity.UserProfile;
import com.ecommerce.userservice.exception.ApiException;
import com.ecommerce.userservice.repository.AddressRepository;
import com.ecommerce.userservice.repository.UserProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserProfileService {

    private final UserProfileRepository profileRepository;
    private final AddressRepository addressRepository;

    public UserProfileService(
            UserProfileRepository profileRepository,
            AddressRepository addressRepository) {
        this.profileRepository = profileRepository;
        this.addressRepository = addressRepository;
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getMyProfile(Long authUserId) {
        return UserProfileResponse.from(getProfileOrThrow(authUserId));
    }

    @Transactional
    public UserProfileResponse upsertMyProfile(Long authUserId, ProfileUpdateRequest request) {
        UserProfile profile = profileRepository.findByAuthUserId(authUserId)
                .orElseGet(() -> {
                    UserProfile created = new UserProfile();
                    created.setAuthUserId(authUserId);
                    return created;
                });

        profile.setFirstName(request.firstName().trim());
        profile.setLastName(request.lastName().trim());
        profile.setPhone(request.phone() == null || request.phone().isBlank() ? null : request.phone().trim());

        return UserProfileResponse.from(profileRepository.save(profile));
    }

    @Transactional(readOnly = true)
    public List<AddressResponse> listMyAddresses(Long authUserId) {
        return profileRepository.findByAuthUserId(authUserId)
                .map(profile -> addressRepository.findByUserIdOrderByIsDefaultDescIdDesc(profile.getId())
                        .stream()
                        .map(AddressResponse::from)
                        .toList())
                .orElseGet(List::of);
    }

    @Transactional
    public AddressResponse createAddress(Long authUserId, AddressRequest request) {
        UserProfile profile = getOrCreateDefaultProfile(authUserId);

        List<Address> existing = addressRepository.findByUserIdOrderByIsDefaultDescIdDesc(profile.getId());
        boolean makeDefault = request.isDefault() || existing.isEmpty();

        if (makeDefault) {
            addressRepository.clearDefaultForUser(profile.getId());
        }

        Address address = new Address();
        address.setUser(profile);
        applyAddressFields(address, request, makeDefault);

        return AddressResponse.from(addressRepository.save(address));
    }

    @Transactional
    public AddressResponse updateAddress(Long authUserId, Long addressId, AddressRequest request) {
        Address address = addressRepository.findByIdAndUserAuthUserId(addressId, authUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Address not found"));

        if (request.isDefault()) {
            addressRepository.clearDefaultForUser(address.getUser().getId());
        }

        applyAddressFields(address, request, request.isDefault());
        return AddressResponse.from(addressRepository.save(address));
    }

    @Transactional
    public void deleteAddress(Long authUserId, Long addressId) {
        Address address = addressRepository.findByIdAndUserAuthUserId(addressId, authUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Address not found"));
        addressRepository.delete(address);
    }

    @Transactional(readOnly = true)
    public AddressResponse getAddressForCheckout(Long authUserId, Long addressId) {
        Address address = addressRepository.findByIdAndUserAuthUserId(addressId, authUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Delivery address not found for user"));
        return AddressResponse.from(address);
    }

    // --- Shared Private Helpers ---

    private UserProfile getProfileOrThrow(Long authUserId) {
        return profileRepository.findByAuthUserId(authUserId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "User profile not found. Please save your profile via PUT /api/users/me first."
                ));
    }

    private UserProfile getOrCreateDefaultProfile(Long authUserId) {
        return profileRepository.findByAuthUserId(authUserId)
                .orElseGet(() -> {
                    UserProfile created = new UserProfile();
                    created.setAuthUserId(authUserId);
                    created.setFirstName("Shopper");
                    created.setLastName("");
                    return profileRepository.save(created);
                });
    }

    private void applyAddressFields(Address address, AddressRequest request, boolean isDefault) {
        address.setLine1(request.line1().trim());
        address.setLine2(request.line2() == null || request.line2().isBlank() ? null : request.line2().trim());
        address.setCity(request.city().trim());
        address.setState(request.state().trim());
        address.setPostalCode(request.postalCode().trim());
        address.setCountry(request.country().trim());
        address.setDefault(isDefault);
    }
}