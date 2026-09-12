package com.pharmacy.core.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.*;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "grn_items")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class GrnItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "grn_item_id")
    private UUID grnItemId;

    @ManyToOne
    @JoinColumn(name = "grn_id", nullable = false)
    private Grn grn;

    @ManyToOne
    @JoinColumn(name = "medicine_id", nullable = false)
    private Medicine medicine;

    @ManyToOne
    @JoinColumn(name = "batch_id", nullable = false)
    private MedicineBatch batch;

    @Column(name = "quantity", nullable = false)
    @NotNull(message = "Quantity is required")
    @Positive(message = "Quantity must be greater than zero")
    private Integer quantity;

    @Column(name = "unit_cost", nullable = false)
    @NotNull(message = "Unit cost is required")
    @PositiveOrZero(message = "Unit cost must be zero or greater")
    private BigDecimal unitCost;

    @Column(name = "total_cost", nullable = false)
    @NotNull(message = "Total cost is required")
    @PositiveOrZero(message = "Total cost must be zero or greater")
    private BigDecimal totalCost;
}