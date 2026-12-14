package com.ecommerce.cartservice.service;

import com.ecommerce.cartservice.client.InventoryClient;
import com.ecommerce.cartservice.client.ProductClient;
import com.ecommerce.cartservice.client.ProductValidationDto;
import com.ecommerce.cartservice.dto.request.AddToCartRequest;
import com.ecommerce.cartservice.dto.response.CartItemResponse;
import com.ecommerce.cartservice.dto.response.CartResponse;
import com.ecommerce.cartservice.dto.response.WishlistItemResponse;
import com.ecommerce.cartservice.entity.Cart;
import com.ecommerce.cartservice.entity.CartItem;
import com.ecommerce.cartservice.entity.WishlistItem;
import com.ecommerce.cartservice.exception.ApiException;
import com.ecommerce.cartservice.repository.CartItemRepository;
import com.ecommerce.cartservice.repository.CartRepository;
import com.ecommerce.cartservice.repository.WishlistRepository;
import feign.FeignException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final WishlistRepository wishlistRepository;
    private final ProductClient productClient;
    private final InventoryClient inventoryClient;

    public CartService(
            CartRepository cartRepository,
            CartItemRepository cartItemRepository,
            WishlistRepository wishlistRepository,
            ProductClient productClient,
            InventoryClient inventoryClient) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.wishlistRepository = wishlistRepository;
        this.productClient = productClient;
        this.inventoryClient = inventoryClient;
    }

    @Transactional
    public CartResponse getCart(Long customerId) {
        Cart cart = getOrCreateCart(customerId);
        List<CartItem> items = cartItemRepository.findByCartIdOrderByIdAsc(cart.getId());
        if (items.isEmpty()) {
            return new CartResponse(cart.getId(), customerId, List.of(), 0, BigDecimal.ZERO, cart.getUpdatedAt());
        }

        List<Long> productIds = items.stream().map(CartItem::getProductId).distinct().toList();
        Map<Long, ProductValidationDto> productMap = fetchProductsMap(productIds);

        List<CartItemResponse> itemDtos = items.stream().map(item -> {
            ProductValidationDto p = productMap.get(item.getProductId());
            BigDecimal price = (p != null && p.price() != null) ? p.price() : BigDecimal.ZERO;
            BigDecimal lineTotal = price.multiply(BigDecimal.valueOf(item.getQuantity()));
            return new CartItemResponse(
                    item.getId(),
                    item.getProductId(),
                    item.getVendorId(),
                    p != null ? p.name() : "Unavailable Product",
                    p != null ? p.sku() : "",
                    price,
                    item.getQuantity(),
                    lineTotal,
                    p != null && p.purchasable()
            );
        }).toList();

        int totalQty = itemDtos.stream().mapToInt(CartItemResponse::quantity).sum();
        BigDecimal cartTotal = itemDtos.stream()
                .map(CartItemResponse::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new CartResponse(cart.getId(), customerId, itemDtos, totalQty, cartTotal, cart.getUpdatedAt());
    }

    @Transactional
    public CartResponse addToCart(Long customerId, AddToCartRequest request) {
        ProductValidationDto product = validatePurchasableProduct(request.productId());
        Cart cart = getOrCreateCart(customerId);

        CartItem item = cartItemRepository.findByCartIdAndProductId(cart.getId(), request.productId())
                .orElseGet(() -> {
                    CartItem created = new CartItem();
                    created.setCart(cart);
                    created.setProductId(request.productId());
                    created.setVendorId(product.vendorId());
                    created.setQuantity(0);
                    return created;
                });

        int newQuantity = item.getQuantity() + request.quantity();
        verifyStockAvailable(request.productId(), newQuantity);

        item.setQuantity(newQuantity);
        cartItemRepository.save(item);
        return getCart(customerId);
    }

    @Transactional
    public CartResponse updateItemQuantity(Long customerId, Long itemId, int newQuantity) {
        CartItem item = cartItemRepository.findByIdAndCartCustomerId(itemId, customerId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Cart item not found"));

        validatePurchasableProduct(item.getProductId());
        verifyStockAvailable(item.getProductId(), newQuantity);

        item.setQuantity(newQuantity);
        cartItemRepository.save(item);
        return getCart(customerId);
    }

    @Transactional
    public CartResponse removeItem(Long customerId, Long itemId) {
        CartItem item = cartItemRepository.findByIdAndCartCustomerId(itemId, customerId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Cart item not found"));
        cartItemRepository.delete(item);
        return getCart(customerId);
    }

    @Transactional
    public void clearCart(Long customerId) {
        cartRepository.findByCustomerId(customerId)
                .ifPresent(cart -> cartItemRepository.deleteByCartId(cart.getId()));
    }

    @Transactional(readOnly = true)
    public List<WishlistItemResponse> getWishlist(Long customerId) {
        List<WishlistItem> saved = wishlistRepository.findByCustomerIdOrderByCreatedAtDesc(customerId);
        if (saved.isEmpty()) {
            return List.of();
        }
        List<Long> productIds = saved.stream().map(WishlistItem::getProductId).distinct().toList();
        Map<Long, ProductValidationDto> productMap = fetchProductsMap(productIds);

        return saved.stream().map(w -> {
            ProductValidationDto p = productMap.get(w.getProductId());
            return new WishlistItemResponse(
                    w.getId(),
                    w.getProductId(),
                    p != null ? p.name() : "Unavailable Product",
                    p != null ? p.price() : BigDecimal.ZERO,
                    p != null && p.purchasable(),
                    w.getCreatedAt()
            );
        }).toList();
    }

    @Transactional
    public List<WishlistItemResponse> addToWishlist(Long customerId, Long productId) {
        validatePurchasableProduct(productId);
        if (!wishlistRepository.existsByCustomerIdAndProductId(customerId, productId)) {
            wishlistRepository.save(new WishlistItem(customerId, productId));
        }
        return getWishlist(customerId);
    }

    @Transactional
    public void removeFromWishlist(Long customerId, Long productId) {
        wishlistRepository.deleteByCustomerIdAndProductId(customerId, productId);
    }

    // --- Shared Private Helpers ---

    private Cart getOrCreateCart(Long customerId) {
        return cartRepository.findByCustomerId(customerId)
                .orElseGet(() -> cartRepository.save(new Cart(customerId)));
    }

    private Map<Long, ProductValidationDto> fetchProductsMap(List<Long> productIds) {
        try {
            return productClient.batchValidate(new ProductClient.BatchRequest(productIds))
                    .stream()
                    .collect(Collectors.toMap(ProductValidationDto::id, Function.identity(), (a, b) -> a));
        } catch (FeignException ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Unable to fetch product details from product-service");
        }
    }

    private ProductValidationDto validatePurchasableProduct(Long productId) {
        Map<Long, ProductValidationDto> map = fetchProductsMap(List.of(productId));
        ProductValidationDto dto = map.get(productId);
        if (dto == null || !dto.purchasable()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Product is unavailable or inactive");
        }
        return dto;
    }

    private void verifyStockAvailable(Long productId, int requestedQty) {
        try {
            InventoryClient.StockInfo stock = inventoryClient.getAvailability(productId);
            if (stock.quantityAvailable() < requestedQty) {
                throw new ApiException(HttpStatus.CONFLICT,
                        "Only " + stock.quantityAvailable() + " unit(s) available in stock");
            }
        } catch (FeignException.NotFound ex) {
            throw new ApiException(HttpStatus.CONFLICT, "Product stock is not initialized yet");
        } catch (FeignException ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Unable to check stock with inventory-service");
        }
    }
}