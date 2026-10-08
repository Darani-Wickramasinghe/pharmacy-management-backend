package com.pharmacy.core.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "sale_returns")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SaleReturn {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "return_id")
    private UUID returnId;

    @ManyToOne
    @JoinColumn(name = "sale_item_id", nullable = false)
    private SaleItem saleItem;

    @Column(name = "quantity", nullable = false)
    @NotNull(message = "Return quantity is required")
    @Positive(message = "Return quantity must be greater than zero")
    private Integer quantity;

    @Column(name = "reason")
    private String reason;

    @ManyToOne
    @JoinColumn(name = "returned_by", nullable = false)
    private User returnedBy;

    @Column(name = "return_date", nullable = false)
    private LocalDateTime returnDate;
}