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
@Table(name = "sales")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Sale {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "sale_id")
    private UUID saleId;

    @Column(name = "invoice_number", nullable = false, unique = true)
    @NotBlank(message = "Invoice number is required")
    private String invoiceNumber;

    @ManyToOne
    @JoinColumn(name = "cashier_id", nullable = false)
    private User cashier;

    @Column(name = "sale_date", nullable = false)
    private LocalDateTime saleDate;

    @Column(name = "subtotal", nullable = false)
    @NotNull(message = "Subtotal is required")
    @PositiveOrZero(message = "Subtotal must be zero or greater")
    private BigDecimal subtotal;

    @Column(name = "discount", nullable = false)
    @NotNull(message = "Discount is required")
    @PositiveOrZero(message = "Discount must be zero or greater")
    private BigDecimal discount;

    @Column(name = "tax", nullable = false)
    @NotNull(message = "Tax is required")
    @PositiveOrZero(message = "Tax must be zero or greater")
    private BigDecimal tax;

    @Column(name = "total_amount", nullable = false)
    private BigDecimal totalAmount;

    @Column(name = "status", nullable = false)
    @NotBlank(message = "Sale status is required")
    private String status;
}