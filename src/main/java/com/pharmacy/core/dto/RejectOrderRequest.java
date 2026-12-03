package com.pharmacy.core.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RejectOrderRequest(

        @NotBlank(message = "A reason is required when rejecting an order")
        @Size(max = 500, message = "Reason must be at most 500 characters")
        String reason
) {
}