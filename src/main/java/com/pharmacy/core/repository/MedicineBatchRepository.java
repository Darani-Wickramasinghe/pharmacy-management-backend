package com.pharmacy.core.repository;

import com.pharmacy.core.entity.MedicineBatch;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MedicineBatchRepository
        extends JpaRepository<MedicineBatch, UUID> {

    List<MedicineBatch> findByMedicineMedicineId(UUID medicineId);

    List<MedicineBatch> findByMedicineMedicineNameIgnoreCase(
            String medicineName);

    boolean existsByMedicine_MedicineIdAndBatchNumberIgnoreCase(
            UUID medicineId,
            String batchNumber);

    // Total stock per medicine, INCLUDING expired batches.
    @Query("""
            SELECT b.medicine.medicineId,
                   SUM(b.quantityAvailable)
            FROM MedicineBatch b
            GROUP BY b.medicine.medicineId
            """)
    List<Object[]> findTotalStockByMedicine();

    // Sellable stock per medicine (expired batches are NOT counted).
    @Query("""
            SELECT b.medicine.medicineId,
                   SUM(b.quantityAvailable)
            FROM MedicineBatch b
            WHERE b.expiryDate > :today
            GROUP BY b.medicine.medicineId
            """)
    List<Object[]> findSellableStockByMedicine(
            @Param("today") LocalDate today);

    // Sellable stock for one medicine. Returns null when no rows match.
    @Query("""
            SELECT SUM(b.quantityAvailable)
            FROM MedicineBatch b
            WHERE b.medicine.medicineId = :medicineId
              AND b.expiryDate > :today
            """)
    Long sumSellableStockByMedicine(
            @Param("medicineId") UUID medicineId,
            @Param("today") LocalDate today);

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

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT b
            FROM MedicineBatch b
            WHERE b.medicine.medicineId = :medicineId
              AND b.expiryDate > :today
              AND b.quantityAvailable > 0
            ORDER BY b.expiryDate ASC, b.batchId ASC
            """)
    List<MedicineBatch> findEligibleBatchesForUpdate(
            @Param("medicineId") UUID medicineId,
            @Param("today") LocalDate today);
}
