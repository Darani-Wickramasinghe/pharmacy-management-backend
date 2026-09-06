package com.pharmacy.core.repository;

import com.pharmacy.core.entity.StockTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface StockTransactionRepository
        extends JpaRepository<StockTransaction, UUID> {

    List<StockTransaction> findByMedicineMedicineId(UUID medicineId);

    List<StockTransaction> findByBatchBatchId(UUID batchId);

    List<StockTransaction> findByTransactionType(String transactionType);

    List<StockTransaction> findByReferenceId(UUID referenceId);

    boolean existsByReferenceTypeAndReferenceId(
            String referenceType,
            UUID referenceId
    );
}