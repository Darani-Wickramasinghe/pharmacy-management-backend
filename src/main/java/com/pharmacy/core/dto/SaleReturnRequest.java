package com.pharmacy.core.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record SaleReturnRequest(

        @NotNull(message = "Return quantity is required")
        @Positive(message = "Return quantity must be greater than zero")
        Integer quantity,

        String reason
) {
}
