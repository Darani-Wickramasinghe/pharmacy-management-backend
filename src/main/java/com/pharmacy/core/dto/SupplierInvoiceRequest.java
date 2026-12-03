package com.pharmacy.core.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.time.LocalDate;

public record SupplierInvoiceRequest(

        @NotBlank(message = "Invoice number is required")
        String invoiceNumber,

        @NotNull(message = "Invoice amount is required")
        @PositiveOrZero(message = "Invoice amount must be zero or greater")
        BigDecimal invoiceAmount,

        @NotNull(message = "Invoice date is required")
        LocalDate invoiceDate
) {
}

