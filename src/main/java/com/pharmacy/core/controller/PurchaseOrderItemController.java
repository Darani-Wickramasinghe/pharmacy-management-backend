package com.pharmacy.core.controller;

import jakarta.validation.Valid;
import com.pharmacy.core.entity.PurchaseOrderItem;
import com.pharmacy.core.service.PurchaseOrderItemService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/purchase-order-items")
public class PurchaseOrderItemController {

    private final PurchaseOrderItemService itemService;

    public PurchaseOrderItemController(
            PurchaseOrderItemService itemService) {

        this.itemService = itemService;
    }

    @GetMapping
    public List<PurchaseOrderItem> getAllItems() {
        return itemService.getAllItems();
    }

    @GetMapping("/{id}")
    public PurchaseOrderItem getItemById(
            @PathVariable UUID id) {

        return itemService.getItemById(id);
    }

    @GetMapping("/order/{purchaseOrderId}")
    public List<PurchaseOrderItem> getItemsByOrder(
            @PathVariable UUID purchaseOrderId) {

        return itemService
                .getItemsByPurchaseOrder(
                        purchaseOrderId);
    }

    @PostMapping(
            "/order/{purchaseOrderId}/medicine/{medicineId}")
    @ResponseStatus(HttpStatus.CREATED)
    public PurchaseOrderItem createItem(
            @PathVariable UUID purchaseOrderId,
            @PathVariable UUID medicineId,
            @RequestBody @Valid PurchaseOrderItem item) {

        return itemService.createItem(
                purchaseOrderId,
                medicineId,
                item);
    }

    @PutMapping("/{id}")
    public PurchaseOrderItem updateItem(
            @PathVariable UUID id,
            @RequestBody @Valid PurchaseOrderItem item) {

        return itemService.updateItem(id, item);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteItem(
            @PathVariable UUID id) {

        itemService.deleteItem(id);
    }
}