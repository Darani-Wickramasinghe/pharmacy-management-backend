package com.pharmacy.core.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.UUID;

public record SaleReturnRequest(

        @NotNull(message = "Return quantity is required")
        @Positive(message = "Return quantity must be greater than zero")
        Integer quantity,

        String reason,

        @NotNull(message = "Returned by user ID is required")
        UUID returnedById
) {
}