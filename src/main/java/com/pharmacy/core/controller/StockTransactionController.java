package com.pharmacy.core.controller;

import com.pharmacy.core.dto.StockAdjustmentRequest;
import com.pharmacy.core.entity.StockTransaction;
import com.pharmacy.core.service.StockTransactionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/stock-transactions")
public class StockTransactionController {

    private final StockTransactionService stockTransactionService;

    public StockTransactionController(
            StockTransactionService stockTransactionService) {

        this.stockTransactionService =
                stockTransactionService;
    }

    @GetMapping
    public List<StockTransaction> getAllTransactions() {

        return stockTransactionService.getAllTransactions();
    }

    @GetMapping("/{id}")
    public StockTransaction getTransactionById(
            @PathVariable UUID id) {

        return stockTransactionService
                .getTransactionById(id);
    }

    @GetMapping("/medicine/{medicineId}")
    public List<StockTransaction> getByMedicine(
            @PathVariable UUID medicineId) {

        return stockTransactionService
                .getByMedicine(medicineId);
    }

    @GetMapping("/batch/{batchId}")
    public List<StockTransaction> getByBatch(
            @PathVariable UUID batchId) {

        return stockTransactionService
                .getByBatch(batchId);
    }

    @GetMapping("/type/{type}")
    public List<StockTransaction> getByType(
            @PathVariable String type) {

        return stockTransactionService
                .getByType(type);
    }

    @PostMapping("/batch/{batchId}/adjust")
    @ResponseStatus(HttpStatus.CREATED)
    public StockTransaction adjustStock(
            @PathVariable UUID batchId,
            @RequestBody @Valid StockAdjustmentRequest request,
            Authentication authentication) {

        return stockTransactionService.createAdjustment(
                batchId,
                request.type(),
                request.quantity(),
                request.reason(),
                authentication.getName());
    }
}