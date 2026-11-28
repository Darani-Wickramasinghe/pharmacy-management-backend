package com.pharmacy.core.repository;

import com.pharmacy.core.entity.MedicineBatch;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.time.LocalDate;

import java.util.List;
import java.util.UUID;
import java.util.Optional;

public interface MedicineBatchRepository
        extends JpaRepository<MedicineBatch, UUID> {

    List<MedicineBatch> findByMedicineMedicineId(UUID medicineId);

    List<MedicineBatch> findByMedicineMedicineNameIgnoreCase(
            String medicineName);

    @Query("""
            SELECT b.medicine.medicineId,
                   SUM(b.quantityAvailable)
            FROM MedicineBatch b
            GROUP BY b.medicine.medicineId
            """)
    List<Object[]> findTotalStockByMedicine();

    List<MedicineBatch> findByExpiryDateBetweenAndQuantityAvailableGreaterThan(
            LocalDate startDate,
            LocalDate endDate,
            Integer quantity
    );

    List<MedicineBatch> findByExpiryDateBeforeAndQuantityAvailableGreaterThan(
            LocalDate date,
            Integer quantity
    );

    Optional<MedicineBatch>
    findFirstByMedicine_MedicineIdAndExpiryDateAfterAndQuantityAvailableGreaterThanOrderByExpiryDateAsc(
            UUID medicineId,
            LocalDate today,
            Integer quantity
    );

    List<MedicineBatch>
    findByMedicine_MedicineIdAndExpiryDateAfterAndQuantityAvailableGreaterThanOrderByExpiryDateAscBatchIdAsc(
            UUID medicineId,
            LocalDate today,
            Integer quantity
    );
}