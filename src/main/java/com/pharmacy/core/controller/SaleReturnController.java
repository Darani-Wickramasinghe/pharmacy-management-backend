package com.pharmacy.core.controller;

import com.pharmacy.core.dto.SaleReturnRequest;
import com.pharmacy.core.entity.SaleReturn;
import com.pharmacy.core.service.CurrentUserService;
import com.pharmacy.core.service.SaleReturnService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/sales")
public class SaleReturnController {

    private final SaleReturnService saleReturnService;
    private final CurrentUserService currentUserService;

    public SaleReturnController(
            SaleReturnService saleReturnService,
            CurrentUserService currentUserService) {

        this.saleReturnService = saleReturnService;
        this.currentUserService = currentUserService;
    }

    @PostMapping("/items/{saleItemId}/returns")
    @ResponseStatus(HttpStatus.CREATED)
    public SaleReturn createReturn(
            @PathVariable UUID saleItemId,
            @Valid @RequestBody SaleReturnRequest request) {

        return saleReturnService.createReturn(
                saleItemId,
                request.quantity(),
                request.reason(),
                currentUserService.getCurrentUserId()
        );
    }

    @GetMapping("/items/{saleItemId}/returns")
    public List<SaleReturn> getReturns(
            @PathVariable UUID saleItemId) {

        return saleReturnService
                .getReturnsBySaleItem(saleItemId);
    }
}
