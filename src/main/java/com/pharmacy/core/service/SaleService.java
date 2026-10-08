package com.pharmacy.core.service;

import com.pharmacy.core.exception.ResourceNotFoundException;
import com.pharmacy.core.entity.Sale;
import com.pharmacy.core.entity.User;
import com.pharmacy.core.repository.SaleRepository;
import com.pharmacy.core.repository.UserRepository;
import org.springframework.stereotype.Service;
import com.pharmacy.core.repository.SaleItemRepository;
import com.pharmacy.core.dto.ReceiptResponse;
import com.pharmacy.core.repository.PaymentRepository;
import com.pharmacy.core.entity.SaleItem;
import com.pharmacy.core.dto.SalesReportResponse;
import com.pharmacy.core.dto.ProfitIncomeReportResponse;

import java.time.LocalDate;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class SaleService {

    private final SaleRepository saleRepository;
    private final UserRepository userRepository;
    private final SaleItemRepository saleItemRepository;
    private final PaymentRepository paymentRepository;

    public SaleService(
            SaleRepository saleRepository,
            UserRepository userRepository,
            SaleItemRepository saleItemRepository,
            PaymentRepository paymentRepository) {

        this.saleRepository = saleRepository;
        this.userRepository = userRepository;
        this.saleItemRepository = saleItemRepository;
        this.paymentRepository = paymentRepository;
    }

    public List<Sale> getAllSales() {
        return saleRepository.findAll();
    }

    public Sale getSaleById(UUID id) {
        return saleRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Sale not found"));
    }

    public List<Sale> getSalesByCashier(UUID cashierId) {
        return saleRepository.findByCashierUserId(cashierId);
    }

    public List<Sale> getSalesByStatus(String status) {
        return saleRepository.findByStatus(status);
    }

    public Sale calculateSaleTotal(UUID saleId) {

        Sale sale =
                saleRepository.findById(saleId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Sale not found"));

        List<com.pharmacy.core.entity.SaleItem> items =
                saleItemRepository.findBySaleSaleId(saleId);

        BigDecimal subtotal =
                items.stream()
                        .map(com.pharmacy.core.entity.SaleItem::getTotalPrice)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal discount =
                sale.getDiscount() == null
                        ? BigDecimal.ZERO
                        : sale.getDiscount();

        BigDecimal tax =
                sale.getTax() == null
                        ? BigDecimal.ZERO
                        : sale.getTax();

        BigDecimal totalAmount =
                subtotal
                        .subtract(discount)
                        .add(tax);

        if (totalAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new RuntimeException(
                    "Total amount cannot be negative");
        }

        sale.setSubtotal(subtotal);
        sale.setTotalAmount(totalAmount);

        return saleRepository.save(sale);
    }
    public ReceiptResponse generateReceipt(UUID saleId) {

        Sale sale =
                saleRepository.findById(saleId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Sale not found"));

        List<SaleItem> items =
                saleItemRepository.findBySaleSaleId(saleId);

        List<com.pharmacy.core.entity.Payment> payments =
                paymentRepository.findBySaleSaleId(saleId);

        return new ReceiptResponse(
                sale,
                items,
                payments
        );
    }

    public Sale createSale(
            UUID cashierId,
            Sale sale) {

        // Check cashier
        User cashier =
                userRepository.findById(cashierId)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Cashier user not found"));

        // Check duplicate invoice number
        if (saleRepository.existsByInvoiceNumber(
                sale.getInvoiceNumber())) {

            throw new RuntimeException(
                    "Invoice number already exists");
        }

        // Validate amounts
        if (sale.getSubtotal() == null ||
                sale.getSubtotal().compareTo(BigDecimal.ZERO) < 0) {

            throw new RuntimeException(
                    "Subtotal must be zero or greater");
        }

        if (sale.getDiscount() == null ||
                sale.getDiscount().compareTo(BigDecimal.ZERO) < 0) {

            throw new RuntimeException(
                    "Discount must be zero or greater");
        }

        if (sale.getTax() == null ||
                sale.getTax().compareTo(BigDecimal.ZERO) < 0) {

            throw new RuntimeException(
                    "Tax must be zero or greater");
        }

        // Calculate total
        BigDecimal totalAmount =
                sale.getSubtotal()
                        .subtract(sale.getDiscount())
                        .add(sale.getTax());

        if (totalAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new RuntimeException(
                    "Total amount cannot be negative");
        }

        sale.setCashier(cashier);

        if (sale.getSaleDate() == null) {
            sale.setSaleDate(LocalDateTime.now());
        }

        sale.setTotalAmount(totalAmount);

        if (sale.getStatus() == null ||
                sale.getStatus().isBlank()) {

            sale.setStatus("COMPLETED");
        }

        return saleRepository.save(sale);
    }

    public Sale updateSale(
            UUID id,
            Sale updatedSale) {

        Sale existingSale =
                saleRepository.findById(id)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Sale not found"));

        existingSale.setSubtotal(
                updatedSale.getSubtotal());

        existingSale.setDiscount(
                updatedSale.getDiscount());

        existingSale.setTax(
                updatedSale.getTax());

        BigDecimal totalAmount =
                updatedSale.getSubtotal()
                        .subtract(updatedSale.getDiscount())
                        .add(updatedSale.getTax());

        if (totalAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new RuntimeException(
                    "Total amount cannot be negative");
        }

        existingSale.setTotalAmount(totalAmount);

        if (updatedSale.getStatus() != null &&
                !updatedSale.getStatus().isBlank()) {

            existingSale.setStatus(
                    updatedSale.getStatus());
        }

        return saleRepository.save(existingSale);
    }

    public SalesReportResponse getSalesReport(
            LocalDate startDate,
            LocalDate endDate) {

        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException(
                    "Start date cannot be after end date");
        }

        LocalDateTime startDateTime =
                startDate.atStartOfDay();

        LocalDateTime endDateTime =
                endDate.plusDays(1).atStartOfDay().minusNanos(1);

        List<Sale> sales =
                saleRepository.findBySaleDateBetweenAndStatus(
                        startDateTime,
                        endDateTime,
                        "COMPLETED");

        BigDecimal totalRevenue =
                sales.stream()
                        .map(Sale::getTotalAmount)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new SalesReportResponse(
                startDate,
                endDate,
                sales.size(),
                totalRevenue
        );
    }

    public ProfitIncomeReportResponse getProfitIncomeReport(
            LocalDate startDate,
            LocalDate endDate) {

        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException(
                    "Start date cannot be after end date");
        }

        LocalDateTime startDateTime = startDate.atStartOfDay();
        LocalDateTime endDateTime =
                endDate.plusDays(1).atStartOfDay().minusNanos(1);

        List<SaleItem> saleItems =
                saleItemRepository.findBySaleSaleDateBetweenAndSaleStatus(
                        startDateTime,
                        endDateTime,
                        "COMPLETED");

        BigDecimal totalRevenue = saleItems.stream()
                .map(SaleItem::getTotalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalCost = saleItems.stream()
                .map(item -> item.getUnitCost()
                        .multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal grossProfit =
                totalRevenue.subtract(totalCost);

        BigDecimal profitMargin = BigDecimal.ZERO;

        if (totalRevenue.compareTo(BigDecimal.ZERO) > 0) {
            profitMargin = grossProfit
                    .divide(totalRevenue, 4, java.math.RoundingMode.HALF_UP)
                    .multiply(BigDecimal.valueOf(100));
        }

        return new ProfitIncomeReportResponse(
                startDate,
                endDate,
                totalRevenue,
                totalCost,
                grossProfit,
                profitMargin
        );
    }

    public void deleteSale(UUID id) {

        if (!saleRepository.existsById(id)) {
            throw new RuntimeException(
                    "Sale not found");
        }

        saleRepository.deleteById(id);
    }
}