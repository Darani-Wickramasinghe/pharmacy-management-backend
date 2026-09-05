package com.pharmacy.core.repository;

import com.pharmacy.core.entity.Medicine;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MedicineRepository
        extends JpaRepository<Medicine, UUID> {

    Optional<Medicine> findByBarcode(String barcode);

    List<Medicine> findByMedicineNameContainingIgnoreCase(
            String medicineName);

    boolean existsByBarcode(String barcode);
}