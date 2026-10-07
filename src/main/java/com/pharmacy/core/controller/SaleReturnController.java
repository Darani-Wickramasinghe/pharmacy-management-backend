package com.pharmacy.core.controller;

import com.pharmacy.core.dto.SaleReturnRequest;
import com.pharmacy.core.entity.SaleReturn;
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

    public SaleReturnController(SaleReturnService saleReturnService) {
        this.saleReturnService = saleReturnService;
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
                request.returnedById()
        );
    }

    @GetMapping("/items/{saleItemId}/returns")
    public List<SaleReturn> getReturns(
            @PathVariable UUID saleItemId) {

        return saleReturnService
                .getReturnsBySaleItem(saleItemId);
    }
}