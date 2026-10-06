package com.pharmacy.core.controller;

import jakarta.validation.Valid;
import com.pharmacy.core.entity.PurchaseOrder;
import com.pharmacy.core.service.PurchaseOrderService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/purchase-orders")
public class PurchaseOrderController {

    private final PurchaseOrderService purchaseOrderService;

    public PurchaseOrderController(
            PurchaseOrderService purchaseOrderService) {

        this.purchaseOrderService = purchaseOrderService;
    }

    @GetMapping
    public List<PurchaseOrder> getAllPurchaseOrders() {
        return purchaseOrderService.getAllPurchaseOrders();
    }

    @GetMapping("/{id}")
    public PurchaseOrder getPurchaseOrderById(
            @PathVariable UUID id) {

        return purchaseOrderService
                .getPurchaseOrderById(id);
    }

    @PostMapping("/supplier/{supplierId}/user/{userId}")
    @ResponseStatus(HttpStatus.CREATED)
    public PurchaseOrder createPurchaseOrder(
            @PathVariable UUID supplierId,
            @PathVariable UUID userId,
            @RequestBody @Valid PurchaseOrder purchaseOrder) {

        return purchaseOrderService
                .createPurchaseOrder(
                        supplierId,
                        userId,
                        purchaseOrder);
    }

    @PutMapping("/{id}")
    public PurchaseOrder updatePurchaseOrder(
            @PathVariable UUID id,
            @RequestBody @Valid PurchaseOrder purchaseOrder) {

        return purchaseOrderService
                .updatePurchaseOrder(
                        id,
                        purchaseOrder);
    }

    @PutMapping("/{id}/accept")
    public PurchaseOrder acceptPurchaseOrder(
            @PathVariable UUID id) {

        return purchaseOrderService
                .acceptPurchaseOrder(id);
    }

    @PutMapping("/{id}/reject")
    public PurchaseOrder rejectPurchaseOrder(
            @PathVariable UUID id) {

        return purchaseOrderService
                .rejectPurchaseOrder(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePurchaseOrder(
            @PathVariable UUID id) {

        purchaseOrderService
                .deletePurchaseOrder(id);
    }
}