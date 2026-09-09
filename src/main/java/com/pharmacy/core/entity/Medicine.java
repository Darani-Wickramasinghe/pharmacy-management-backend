package com.pharmacy.core.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "medicines")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Medicine {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "medicine_id")
    private UUID medicineId;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "category_id", nullable = false)
    private MedicineCategory category;

    @Column(name = "medicine_name", nullable = false)
    @NotBlank(message = "Medicine name is required")
    private String medicineName;

    @Column(name = "generic_name")
    @NotBlank(message = "Generic name is required")
    private String genericName;

    @Column(unique = true)
    @NotBlank(message = "Barcode is required")
    private String barcode;

    @NotBlank(message = "Unit is required")
    private String unit;

    @Column(name = "reorder_level")
    @NotNull(message = "Reorder level is required")
    @PositiveOrZero(message = "Reorder level must be zero or greater")
    private Integer reorderLevel;

    @NotBlank(message = "Medicine status is required")
    private String status;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}