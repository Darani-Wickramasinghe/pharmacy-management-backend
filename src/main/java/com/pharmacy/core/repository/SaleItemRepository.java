package com.pharmacy.core.repository;

import com.pharmacy.core.entity.SaleItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SaleItemRepository
        extends JpaRepository<SaleItem, UUID> {

    List<SaleItem> findBySaleSaleId(UUID saleId);

    List<SaleItem> findByMedicineMedicineId(UUID medicineId);

    List<SaleItem> findByBatchBatchId(UUID batchId);

    List<SaleItem> findByLineGroupIdOrderByBatch_ExpiryDateAsc(UUID lineGroupId);

    List<SaleItem> findBySaleSaleDateBetweenAndSaleStatus(
            java.time.LocalDateTime startDateTime,
            java.time.LocalDateTime endDateTime,
            String status);
}
