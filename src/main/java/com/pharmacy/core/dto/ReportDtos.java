package com.pharmacy.core.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ReportDtos {

    private ReportDtos() {
    }

    public record SalesSummaryRow(
            String period,
            int salesCount,
            BigDecimal grossSales,
            BigDecimal returnsAmount,
            BigDecimal netSales
    ) {
    }

    public record SalesSummaryReport(
            LocalDate startDate,
            LocalDate endDate,
            String groupBy,
            int totalSales,
            BigDecimal grossSales,
            BigDecimal returnsAmount,
            BigDecimal netSales,
            List<SalesSummaryRow> rows
    ) {
    }

    public record StockReportRow(
            UUID medicineId,
            String medicineName,
            int sellableQuantity,
            int expiredQuantity,
            int reorderLevel,
            boolean lowStock,
            BigDecimal stockValue
    ) {
    }

    public record StockReport(
            LocalDate asOf,
            int medicineCount,
            int lowStockCount,
            BigDecimal totalStockValue,
            BigDecimal expiredStockValue,
            List<StockReportRow> rows
    ) {
    }

    public record PurchaseSupplierRow(
            UUID supplierId,
            String supplierName,
            int grnCount,
            BigDecimal totalAmount
    ) {
    }

    public record PurchaseReport(
            LocalDate startDate,
            LocalDate endDate,
            int grnCount,
            BigDecimal totalPurchased,
            Map<String, Long> purchaseOrdersByStatus,
            List<PurchaseSupplierRow> suppliers
    ) {
    }

    public record ExpiryReportRow(
            UUID batchId,
            UUID medicineId,
            String medicineName,
            String batchNumber,
            LocalDate expiryDate,
            long daysToExpiry,
            int quantityAvailable,
            BigDecimal valueAtRisk
    ) {
    }

    public record ExpiryReport(
            LocalDate asOf,
            int days,
            int expiredBatchCount,
            int nearExpiryBatchCount,
            BigDecimal expiredValue,
            BigDecimal nearExpiryValue,
            List<ExpiryReportRow> expired,
            List<ExpiryReportRow> nearExpiry
    ) {
    }

    public record DailyIncome(
            UUID cashierId,
            LocalDate date,
            int salesCount,
            BigDecimal totalIncome
    ) {
    }
}

