package com.ecommerce.cartservice.controller;

import com.ecommerce.cartservice.dto.request.AddToCartRequest;
import com.ecommerce.cartservice.dto.request.UpdateCartQuantityRequest;
import com.ecommerce.cartservice.dto.response.CartResponse;
import com.ecommerce.cartservice.dto.response.WishlistItemResponse;
import com.ecommerce.cartservice.service.CartService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    public ResponseEntity<CartResponse> getMyCart(
            @RequestHeader("X-User-Id") Long customerId) {
        return ResponseEntity.ok(cartService.getCart(customerId));
    }

    @PostMapping("/items")
    public ResponseEntity<CartResponse> addItem(
            @RequestHeader("X-User-Id") Long customerId,
            @Valid @RequestBody AddToCartRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(cartService.addToCart(customerId, request));
    }

    @PatchMapping("/items/{itemId}")
    public ResponseEntity<CartResponse> updateQuantity(
            @RequestHeader("X-User-Id") Long customerId,
            @PathVariable Long itemId,
            @Valid @RequestBody UpdateCartQuantityRequest request) {
        return ResponseEntity.ok(cartService.updateItemQuantity(customerId, itemId, request.quantity()));
    }

    @DeleteMapping("/items/{itemId}")
    public ResponseEntity<CartResponse> removeItem(
            @RequestHeader("X-User-Id") Long customerId,
            @PathVariable Long itemId) {
        return ResponseEntity.ok(cartService.removeItem(customerId, itemId));
    }

    @GetMapping("/wishlist")
    public ResponseEntity<List<WishlistItemResponse>> getWishlist(
            @RequestHeader("X-User-Id") Long customerId) {
        return ResponseEntity.ok(cartService.getWishlist(customerId));
    }

    @PostMapping("/wishlist/{productId}")
    public ResponseEntity<List<WishlistItemResponse>> addToWishlist(
            @RequestHeader("X-User-Id") Long customerId,
            @PathVariable Long productId) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(cartService.addToWishlist(customerId, productId));
    }

    @DeleteMapping("/wishlist/{productId}")
    public ResponseEntity<Void> removeFromWishlist(
            @RequestHeader("X-User-Id") Long customerId,
            @PathVariable Long productId) {
        cartService.removeFromWishlist(customerId, productId);
        return ResponseEntity.noContent().build();
    }
}