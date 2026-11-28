package com.pharmacy.core.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "grns")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Grn {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "grn_id")
    private UUID grnId;

    @Column(name = "grn_number", nullable = false, unique = true)
    @NotBlank(message = "GRN number is required")
    private String grnNumber;

    @ManyToOne
    @JoinColumn(name = "supplier_id", nullable = false)
    private Supplier supplier;

    @ManyToOne
    @JoinColumn(name = "received_by", nullable = false)
    private User receivedBy;

    // Optional: the purchase order this delivery fulfils.
    @ManyToOne
    @JoinColumn(name = "purchase_order_id")
    private PurchaseOrder purchaseOrder;

    @Column(name = "supplier_invoice_no")
    private String supplierInvoiceNo;

    @Column(name = "received_date")
    @NotNull(message = "Received date is required")
    private LocalDateTime receivedDate;

    @Column(name = "total_amount")
    @NotNull(message = "Total amount is required")
    @PositiveOrZero(message = "Total amount must be zero or greater")
    private BigDecimal totalAmount;

    @Column(name = "status")
    @NotBlank(message = "GRN status is required")
    private String status;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (receivedDate == null) {
            receivedDate = LocalDateTime.now();
        }
    }
}
