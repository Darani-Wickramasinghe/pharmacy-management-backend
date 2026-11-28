package com.pharmacy.core.controller;

import com.pharmacy.core.entity.PurchaseOrder;
import com.pharmacy.core.service.CurrentUserService;
import com.pharmacy.core.service.PurchaseOrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/purchase-orders")
public class PurchaseOrderController {

    private final PurchaseOrderService purchaseOrderService;
    private final CurrentUserService currentUserService;

    public PurchaseOrderController(
            PurchaseOrderService purchaseOrderService,
            CurrentUserService currentUserService) {

        this.purchaseOrderService = purchaseOrderService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    public List<PurchaseOrder> getAllPurchaseOrders() {
        return purchaseOrderService.getAllPurchaseOrders();
    }

    @GetMapping("/{id}")
    public PurchaseOrder getPurchaseOrderById(
            @PathVariable UUID id) {

        return purchaseOrderService.getPurchaseOrderById(id);
    }

    // The creator is the logged-in user. The old
    // ".../supplier/{supplierId}/user/{userId}" URL was removed.
    @PostMapping("/supplier/{supplierId}")
    @ResponseStatus(HttpStatus.CREATED)
    public PurchaseOrder createPurchaseOrder(
            @PathVariable UUID supplierId,
            @RequestBody @Valid PurchaseOrder purchaseOrder) {

        return purchaseOrderService.createPurchaseOrder(
                supplierId,
                currentUserService.getCurrentUserId(),
                purchaseOrder);
    }

    @PutMapping("/{id}")
    public PurchaseOrder updatePurchaseOrder(
            @PathVariable UUID id,
            @RequestBody @Valid PurchaseOrder purchaseOrder) {

        return purchaseOrderService.updatePurchaseOrder(
                id,
                purchaseOrder);
    }

    // PENDING -> SENT (the supplier is notified)
    @PostMapping("/{id}/send")
    public PurchaseOrder sendPurchaseOrder(
            @PathVariable UUID id) {

        return purchaseOrderService.sendPurchaseOrder(
                id,
                currentUserService.getCurrentUser());
    }

    // PENDING / SENT -> CANCELLED
    @PostMapping("/{id}/cancel")
    public PurchaseOrder cancelPurchaseOrder(
            @PathVariable UUID id) {

        return purchaseOrderService.cancelPurchaseOrder(
                id,
                currentUserService.getCurrentUser());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePurchaseOrder(
            @PathVariable UUID id) {

        purchaseOrderService.deletePurchaseOrder(id);
    }
}