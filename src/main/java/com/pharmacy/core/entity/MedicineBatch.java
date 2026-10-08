package com.pharmacy.core.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "medicine_batches")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class MedicineBatch {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "batch_id")
    private UUID batchId;

    @ManyToOne
    @JoinColumn(name = "medicine_id", nullable = false)
    private Medicine medicine;

    @Column(name = "batch_number", nullable = false)
    @NotBlank(message = "Batch number is required")
    private String batchNumber;

    @Column(name = "expiry_date", nullable = false)
    @NotNull(message = "Expiry date is required")
    private LocalDate expiryDate;

    @Column(name = "purchase_price", nullable = false)
    @NotNull(message = "Purchase price is required")
    @PositiveOrZero(message = "Purchase price must be zero or greater")
    private BigDecimal purchasePrice;

    @Column(name = "selling_price", nullable = false)
    @NotNull(message = "Selling price is required")
    @PositiveOrZero(message = "Selling price must be zero or greater")
    private BigDecimal sellingPrice;

    @Column(name = "quantity_received", nullable = false)
    @NotNull(message = "Quantity received is required")
    @PositiveOrZero(message = "Quantity received must be zero or greater")
    private Integer quantityReceived;

    @Column(name = "quantity_available", nullable = false)
    @NotNull(message = "Quantity available is required")
    @PositiveOrZero(message = "Quantity available must be zero or greater")
    private Integer quantityAvailable;

    @Column(name = "created_at")
    private LocalDateTime createdAt;
}