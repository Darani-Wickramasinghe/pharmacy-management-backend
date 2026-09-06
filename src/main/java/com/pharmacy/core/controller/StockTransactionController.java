package com.pharmacy.core.controller;

import com.pharmacy.core.entity.StockTransaction;
import com.pharmacy.core.service.StockTransactionService;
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

    @PostMapping("/grn-item/{grnItemId}/user/{userId}")
    public StockTransaction createGrnTransaction(
            @PathVariable UUID grnItemId,
            @PathVariable UUID userId) {

        return stockTransactionService
                .createGrnTransaction(
                        grnItemId,
                        userId
                );
    }
}