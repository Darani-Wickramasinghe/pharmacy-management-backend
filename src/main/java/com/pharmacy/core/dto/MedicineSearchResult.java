package com.pharmacy.core.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record MedicineSearchResult(
        UUID medicineId,
        String medicineName,
        String genericName,
        String barcode,
        String unit,
        String status,
        Integer availableQuantity,
        UUID nextBatchId,
        String nextBatchNumber,
        LocalDate nextBatchExpiryDate,
        BigDecimal sellingPrice
) {
}