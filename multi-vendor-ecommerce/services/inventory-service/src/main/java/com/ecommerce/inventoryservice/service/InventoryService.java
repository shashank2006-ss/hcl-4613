package com.ecommerce.inventoryservice.service;

import com.ecommerce.inventoryservice.client.VendorClient;
import com.ecommerce.inventoryservice.client.VendorSummaryDto;
import com.ecommerce.inventoryservice.dto.request.InitInventoryRequest;
import com.ecommerce.inventoryservice.dto.request.ReserveStockItem;
import com.ecommerce.inventoryservice.dto.request.ReserveStockRequest;
import com.ecommerce.inventoryservice.dto.response.InventoryResponse;
import com.ecommerce.inventoryservice.dto.response.ReservationResponse;
import com.ecommerce.inventoryservice.entity.*;
import com.ecommerce.inventoryservice.exception.ApiException;
import com.ecommerce.inventoryservice.repository.InventoryRepository;
import com.ecommerce.inventoryservice.repository.StockMovementRepository;
import com.ecommerce.inventoryservice.repository.StockReservationRepository;
import feign.FeignException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;

@Service
public class InventoryService {

    private final InventoryRepository inventoryRepository;
    private final StockReservationRepository reservationRepository;
    private final StockMovementRepository movementRepository;
    private final VendorClient vendorClient;
    private final long reservationTtlMinutes;

    public InventoryService(
            InventoryRepository inventoryRepository,
            StockReservationRepository reservationRepository,
            StockMovementRepository movementRepository,
            VendorClient vendorClient,
            @Value("${app.inventory.reservation-ttl-minutes}") long reservationTtlMinutes) {
        this.inventoryRepository = inventoryRepository;
        this.reservationRepository = reservationRepository;
        this.movementRepository = movementRepository;
        this.vendorClient = vendorClient;
        this.reservationTtlMinutes = reservationTtlMinutes;
    }

    @Transactional(readOnly = true)
    public InventoryResponse getByProductId(Long productId) {
        Inventory inv = inventoryRepository.findByProductId(productId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Inventory record not found for product"));
        return InventoryResponse.from(inv);
    }

    @Transactional
    public InventoryResponse initInventory(InitInventoryRequest request) {
        return inventoryRepository.findByProductId(request.productId())
                .map(InventoryResponse::from)
                .orElseGet(() -> {
                    Inventory inv = new Inventory();
                    inv.setProductId(request.productId());
                    inv.setVendorId(request.vendorId());
                    inv.setQuantityAvailable(request.initialQuantity());
                    inv.setQuantityReserved(0);
                    Inventory saved = inventoryRepository.save(inv);
                    movementRepository.save(new StockMovement(
                            request.productId(), MovementType.INIT, request.initialQuantity(), "PRODUCT-" + request.productId()));
                    return InventoryResponse.from(saved);
                });
    }

    @Transactional
    public InventoryResponse updateVendorStock(Long authUserId, Long productId, int newQuantityAvailable) {
        Long vendorId = resolveApprovedVendorId(authUserId);
        Inventory inv = inventoryRepository.findByProductIdForUpdate(productId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Inventory record not found for product"));

        if (!inv.getVendorId().equals(vendorId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only update stock for your own products");
        }

        int delta = newQuantityAvailable - inv.getQuantityAvailable();
        inv.setQuantityAvailable(newQuantityAvailable);
        Inventory saved = inventoryRepository.save(inv);

        movementRepository.save(new StockMovement(
                productId, MovementType.RESTOCK, delta, "VENDOR-" + vendorId));
        return InventoryResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<InventoryResponse> getVendorLowStock(Long authUserId, int threshold) {
        Long vendorId = resolveApprovedVendorId(authUserId);
        return inventoryRepository.findByVendorIdAndQuantityAvailableLessThanEqual(vendorId, threshold)
                .stream()
                .map(InventoryResponse::from)
                .toList();
    }

    @Transactional
    public ReservationResponse reserveStock(ReserveStockRequest request) {
        List<StockReservation> existing = reservationRepository.findByOrderId(request.orderId());
        if (!existing.isEmpty()) {
            StockReservation first = existing.get(0);
            return new ReservationResponse(request.orderId(), first.getStatus(), first.getExpiresAt(), existing.size());
        }

        Instant expiresAt = Instant.now().plus(reservationTtlMinutes, ChronoUnit.MINUTES);

        // Sort by productId to acquire MySQL row locks in a consistent order (prevents deadlocks!)
        List<ReserveStockItem> sortedItems = request.items().stream()
                .sorted(Comparator.comparing(ReserveStockItem::productId))
                .toList();

        for (ReserveStockItem item : sortedItems) {
            Inventory inv = inventoryRepository.findByProductIdForUpdate(item.productId())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,
                            "Inventory missing for product " + item.productId()));

            if (inv.getQuantityAvailable() < item.quantity()) {
                throw new ApiException(HttpStatus.CONFLICT,
                        "Insufficient stock for product " + item.productId());
            }

            inv.setQuantityAvailable(inv.getQuantityAvailable() - item.quantity());
            inv.setQuantityReserved(inv.getQuantityReserved() + item.quantity());
            inventoryRepository.save(inv);

            StockReservation res = new StockReservation();
            res.setOrderId(request.orderId());
            res.setProductId(item.productId());
            res.setQuantity(item.quantity());
            res.setStatus(ReservationStatus.RESERVED);
            res.setExpiresAt(expiresAt);
            reservationRepository.save(res);

            movementRepository.save(new StockMovement(
                    item.productId(), MovementType.RESERVE, item.quantity(), "ORDER-" + request.orderId()));
        }

        return new ReservationResponse(request.orderId(), ReservationStatus.RESERVED, expiresAt, sortedItems.size());
    }

    @Transactional
    public void confirmOrderReservations(Long orderId) {
        List<StockReservation> reservations = reservationRepository.findByOrderId(orderId);
        for (StockReservation res : reservations) {
            if (res.getStatus() != ReservationStatus.RESERVED) {
                continue;
            }
            Inventory inv = inventoryRepository.findByProductIdForUpdate(res.getProductId())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Inventory missing"));

            inv.setQuantityReserved(Math.max(0, inv.getQuantityReserved() - res.getQuantity()));
            inventoryRepository.save(inv);

            res.setStatus(ReservationStatus.CONFIRMED);
            reservationRepository.save(res);

            movementRepository.save(new StockMovement(
                    res.getProductId(), MovementType.CONFIRM, res.getQuantity(), "ORDER-" + orderId));
        }
    }

    @Transactional
    public void releaseOrderReservations(Long orderId) {
        List<StockReservation> reservations = reservationRepository.findByOrderId(orderId);
        for (StockReservation res : reservations) {
            if (res.getStatus() == ReservationStatus.RESERVED) {
                releaseSingleReservation(res, ReservationStatus.RELEASED, MovementType.RELEASE);
            }
        }
    }

    @Scheduled(fixedDelay = 60000)
    @Transactional
    public void expireStaleReservations() {
        List<StockReservation> stale = reservationRepository
                .findByStatusAndExpiresAtBefore(ReservationStatus.RESERVED, Instant.now());
        for (StockReservation res : stale) {
            releaseSingleReservation(res, ReservationStatus.EXPIRED, MovementType.EXPIRE);
        }
    }

    // --- Shared Private Helpers ---

    private void releaseSingleReservation(
            StockReservation res, ReservationStatus targetStatus, MovementType movementType) {
        inventoryRepository.findByProductIdForUpdate(res.getProductId()).ifPresent(inv -> {
            inv.setQuantityAvailable(inv.getQuantityAvailable() + res.getQuantity());
            inv.setQuantityReserved(Math.max(0, inv.getQuantityReserved() - res.getQuantity()));
            inventoryRepository.save(inv);
        });
        res.setStatus(targetStatus);
        reservationRepository.save(res);

        movementRepository.save(new StockMovement(
                res.getProductId(), movementType, res.getQuantity(), "ORDER-" + res.getOrderId()));
    }

    private Long resolveApprovedVendorId(Long authUserId) {
        try {
            VendorSummaryDto vendor = vendorClient.getVendorByAuthUserId(authUserId);
            if (!"APPROVED".equalsIgnoreCase(vendor.status())) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Vendor account must be APPROVED");
            }
            return vendor.id();
        } catch (FeignException.NotFound ex) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Vendor profile not found");
        } catch (FeignException ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Unable to verify vendor with vendor-service");
        }
    }
}