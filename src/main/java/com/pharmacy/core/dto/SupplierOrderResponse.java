package com.pharmacy.core.dto;

import com.pharmacy.core.entity.PurchaseOrder;
import com.pharmacy.core.entity.PurchaseOrderItem;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record SupplierOrderResponse(
        UUID purchaseOrderId,
        String orderNumber,
        LocalDateTime orderDate,
        LocalDate expectedDate,
        String status,
        BigDecimal totalAmount,
        LocalDateTime sentAt,
        LocalDateTime respondedAt,
        String responseNote,
        String invoiceNumber,
        BigDecimal invoiceAmount,
        LocalDate invoiceDate,
        List<Item> items
) {

    public record Item(
            UUID medicineId,
            String medicineName,
            Integer quantity,
            BigDecimal unitPrice,
            BigDecimal totalPrice
    ) {
    }

    public static SupplierOrderResponse from(
            PurchaseOrder order,
            List<PurchaseOrderItem> items) {

        return new SupplierOrderResponse(
                order.getPurchaseOrderId(),
                order.getOrderNumber(),
                order.getOrderDate(),
                order.getExpectedDate(),
                order.getStatus(),
                order.getTotalAmount(),
                order.getSentAt(),
                order.getRespondedAt(),
                order.getResponseNote(),
                order.getInvoiceNumber(),
                order.getInvoiceAmount(),
                order.getInvoiceDate(),
                items.stream()
                        .map(item -> new Item(
                                item.getMedicine().getMedicineId(),
                                item.getMedicine().getMedicineName(),
                                item.getQuantity(),
                                item.getUnitPrice(),
                                item.getTotalPrice()))
                        .toList()
        );
    }
}
