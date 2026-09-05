package com.pharmacy.core.repository;

import com.pharmacy.core.entity.MedicineBatch;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface MedicineBatchRepository
        extends JpaRepository<MedicineBatch, UUID> {

    List<MedicineBatch> findByMedicineMedicineId(UUID medicineId);

    List<MedicineBatch> findByMedicineMedicineNameIgnoreCase(
            String medicineName);
}