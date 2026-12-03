package com.pharmacy.core.controller;

import com.pharmacy.core.dto.RejectOrderRequest;
import com.pharmacy.core.dto.SupplierInvoiceRequest;
import com.pharmacy.core.dto.SupplierOrderResponse;
import com.pharmacy.core.service.CurrentUserService;
import com.pharmacy.core.service.PurchaseOrderService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/supplier-portal")
public class SupplierPortalController {

    private final PurchaseOrderService purchaseOrderService;
    private final CurrentUserService currentUserService;

    public SupplierPortalController(
            PurchaseOrderService purchaseOrderService,
            CurrentUserService currentUserService) {

        this.purchaseOrderService = purchaseOrderService;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/orders")
    public List<SupplierOrderResponse> getMyOrders() {

        return purchaseOrderService.getOrdersForSupplier(
                currentUserService.getCurrentUser());
    }

    @GetMapping("/orders/{id}")
    public SupplierOrderResponse getMyOrder(
            @PathVariable UUID id) {

        return purchaseOrderService.getOrderForSupplier(
                id,
                currentUserService.getCurrentUser());
    }

    @PostMapping("/orders/{id}/accept")
    public SupplierOrderResponse accept(
            @PathVariable UUID id) {

        return purchaseOrderService.acceptOrder(
                id,
                currentUserService.getCurrentUser());
    }

    @PostMapping("/orders/{id}/reject")
    public SupplierOrderResponse reject(
            @PathVariable UUID id,
            @RequestBody @Valid RejectOrderRequest request) {

        return purchaseOrderService.rejectOrder(
                id,
                request.reason(),
                currentUserService.getCurrentUser());
    }

    @PostMapping("/orders/{id}/invoice")
    public SupplierOrderResponse provideInvoice(
            @PathVariable UUID id,
            @RequestBody @Valid SupplierInvoiceRequest request) {

        return purchaseOrderService.provideInvoice(
                id,
                request,
                currentUserService.getCurrentUser());
    }
}