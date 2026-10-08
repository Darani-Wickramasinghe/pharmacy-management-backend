package com.pharmacy.core.controller;

import jakarta.validation.Valid;
import com.pharmacy.core.entity.SaleItem;
import com.pharmacy.core.service.SaleItemService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/sale-items")
public class SaleItemController {

    private final SaleItemService saleItemService;

    public SaleItemController(
            SaleItemService saleItemService) {

        this.saleItemService = saleItemService;
    }

    @GetMapping
    public List<SaleItem> getAllItems() {
        return saleItemService.getAllItems();
    }

    @GetMapping("/{id}")
    public SaleItem getItemById(
            @PathVariable UUID id) {

        return saleItemService.getItemById(id);
    }

    @GetMapping("/sale/{saleId}")
    public List<SaleItem> getItemsBySale(
            @PathVariable UUID saleId) {

        return saleItemService
                .getItemsBySale(saleId);
    }

    @GetMapping("/medicine/{medicineId}")
    public List<SaleItem> getItemsByMedicine(
            @PathVariable UUID medicineId) {

        return saleItemService
                .getItemsByMedicine(medicineId);
    }

    @GetMapping("/batch/{batchId}")
    public List<SaleItem> getItemsByBatch(
            @PathVariable UUID batchId) {

        return saleItemService
                .getItemsByBatch(batchId);
    }

    @PostMapping(
            "/sale/{saleId}/medicine/{medicineId}/batch/{batchId}")
    @ResponseStatus(HttpStatus.CREATED)
    public SaleItem createItem(
            @PathVariable UUID saleId,
            @PathVariable UUID medicineId,
            @PathVariable UUID batchId,
            @RequestBody @Valid SaleItem item) {

        return saleItemService.createItem(
                saleId,
                medicineId,
                batchId,
                item
        );
    }

    @PutMapping("/{id}")
    public SaleItem updateItem(
            @PathVariable UUID id,
            @RequestBody @Valid SaleItem item) {

        return saleItemService.updateItem(
                id,
                item
        );
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteItem(
            @PathVariable UUID id) {

        saleItemService.deleteItem(id);
    }
}