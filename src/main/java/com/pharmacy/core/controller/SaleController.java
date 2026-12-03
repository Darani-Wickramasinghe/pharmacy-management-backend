package com.pharmacy.core.controller;

import com.pharmacy.core.dto.ReceiptResponse;
import com.pharmacy.core.dto.SalesReportResponse;
import com.pharmacy.core.entity.Sale;
import com.pharmacy.core.entity.User;
import com.pharmacy.core.exception.ResourceNotFoundException;
import com.pharmacy.core.service.CurrentUserService;
import com.pharmacy.core.service.SaleService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/sales")
public class SaleController {

    private final SaleService saleService;
    private final CurrentUserService currentUserService;

    public SaleController(
            SaleService saleService,
            CurrentUserService currentUserService) {

        this.saleService = saleService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    public List<Sale> getAllSales() {

        User user = currentUserService.getCurrentUser();

        if (currentUserService.hasRole(user, "CASHIER")) {
            return saleService.getSalesByCashier(user.getUserId());
        }

        return saleService.getAllSales();
    }

    @GetMapping("/mine")
    public List<Sale> getMySales() {
        return saleService.getSalesByCashier(
                currentUserService.getCurrentUserId());
    }

    @GetMapping("/{id}")
    public Sale getSaleById(
            @PathVariable UUID id) {

        return ensureCanAccess(saleService.getSaleById(id));
    }

    @GetMapping("/cashier/{cashierId}")
    public List<Sale> getSalesByCashier(
            @PathVariable UUID cashierId) {

        User user = currentUserService.getCurrentUser();

        if (currentUserService.hasRole(user, "CASHIER")
                && !user.getUserId().equals(cashierId)) {

            throw new ResourceNotFoundException("Sale not found");
        }

        return saleService.getSalesByCashier(cashierId);
    }

    @GetMapping("/status/{status}")
    public List<Sale> getSalesByStatus(
            @PathVariable String status) {

        User user = currentUserService.getCurrentUser();

        List<Sale> sales = saleService.getSalesByStatus(status);

        if (currentUserService.hasRole(user, "CASHIER")) {
            return sales.stream()
                    .filter(sale -> sale.getCashier().getUserId()
                            .equals(user.getUserId()))
                    .toList();
        }

        return sales;
    }

    @GetMapping("/{id}/calculate")
    public Sale calculateSaleTotal(
            @PathVariable UUID id) {

        ensureCanAccess(saleService.getSaleById(id));

        return saleService.calculateSaleTotal(id);
    }

    @GetMapping("/{id}/receipt")
    public ReceiptResponse generateReceipt(
            @PathVariable UUID id) {

        ensureCanAccess(saleService.getSaleById(id));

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

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Sale createSale(
            @RequestBody @Valid Sale sale) {

        return saleService.createSale(
                currentUserService.getCurrentUserId(),
                sale
        );
    }

    @PutMapping("/{id}")
    public Sale updateSale(
            @PathVariable UUID id,
            @RequestBody @Valid Sale sale) {

        ensureCanAccess(saleService.getSaleById(id));

        return saleService.updateSale(
                id,
                sale
        );
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSale(
            @PathVariable UUID id) {

        ensureCanAccess(saleService.getSaleById(id));

        saleService.deleteSale(id);
    }

    // A cashier can only work with their own sales.
    private Sale ensureCanAccess(Sale sale) {

        User user = currentUserService.getCurrentUser();

        if (currentUserService.hasRole(user, "CASHIER")
                && !sale.getCashier().getUserId()
                .equals(user.getUserId())) {

            throw new ResourceNotFoundException("Sale not found");
        }

        return sale;
    }
}