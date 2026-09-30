package com.pharmacy.core.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.UUID;

@Getter
@AllArgsConstructor
public class StockViewResponse {

    private UUID medicineId;
    private String medicineName;
    private Integer quantityAvailable;
}