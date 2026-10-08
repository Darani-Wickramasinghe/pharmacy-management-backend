package com.pharmacy.core.dto;

import com.pharmacy.core.entity.Payment;
import com.pharmacy.core.entity.Sale;
import com.pharmacy.core.entity.SaleItem;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@Getter
@AllArgsConstructor
public class ReceiptResponse {

    private Sale sale;
    private List<SaleItem> items;
    private List<Payment> payments;
}