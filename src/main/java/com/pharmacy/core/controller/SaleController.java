package com.pharmacy.core.controller;

import jakarta.validation.Valid;
import com.pharmacy.core.entity.Sale;
import com.pharmacy.core.service.SaleService;
import org.springframework.http.HttpStatus;
import com.pharmacy.core.dto.ReceiptResponse;
import com.pharmacy.core.dto.SalesReportResponse;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/sales")
public class SaleController {

    private final SaleService saleService;

    public SaleController(SaleService saleService) {
        this.saleService = saleService;
    }

    @GetMapping
    public List<Sale> getAllSales() {
        return saleService.getAllSales();
    }

    @GetMapping("/{id}")
    public Sale getSaleById(
            @PathVariable UUID id) {

        return saleService.getSaleById(id);
    }

    @GetMapping("/cashier/{cashierId}")
    public List<Sale> getSalesByCashier(
            @PathVariable UUID cashierId) {

        return saleService.getSalesByCashier(cashierId);
    }

    @GetMapping("/status/{status}")
    public List<Sale> getSalesByStatus(
            @PathVariable String status) {

        return saleService.getSalesByStatus(status);
    }

    @GetMapping("/{id}/calculate")
    public Sale calculateSaleTotal(
            @PathVariable UUID id) {

        return saleService.calculateSaleTotal(id);
    }
    @GetMapping("/{id}/receipt")
    public ReceiptResponse generateReceipt(
            @PathVariable UUID id) {

        return saleService.generateReceipt(id);
    }
    @GetMapping("/report/sales")
    public SalesReportResponse getSalesReport(
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate) {

        return saleService.getSalesReport(
                startDate,
                endDate
        );
    }

    @PostMapping("/cashier/{cashierId}")
    @ResponseStatus(HttpStatus.CREATED)
    public Sale createSale(
            @PathVariable UUID cashierId,
            @RequestBody @Valid Sale sale) {

        return saleService.createSale(
                cashierId,
                sale
        );
    }

    @PutMapping("/{id}")
    public Sale updateSale(
            @PathVariable UUID id,
            @RequestBody @Valid Sale sale) {

        return saleService.updateSale(
                id,
                sale
        );
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSale(
            @PathVariable UUID id) {

        saleService.deleteSale(id);
    }
}