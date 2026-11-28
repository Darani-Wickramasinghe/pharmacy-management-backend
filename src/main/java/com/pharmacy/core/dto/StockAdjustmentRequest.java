package com.pharmacy.core.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record StockAdjustmentRequest(

        @NotBlank(message = "Adjustment type is required")
        String type,

        @NotNull(message = "Quantity is required")
        @Positive(message = "Quantity must be greater than zero")
        Integer quantity,

        @NotBlank(message = "Reason is required")
        String reason
) {
}