package com.pharmacy.core.service;

import com.pharmacy.core.entity.Medicine;
import com.pharmacy.core.entity.MedicineBatch;
import com.pharmacy.core.exception.ResourceNotFoundException;
import com.pharmacy.core.repository.MedicineBatchRepository;
import com.pharmacy.core.repository.MedicineRepository;
import com.pharmacy.core.repository.StockTransactionRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class MedicineBatchService {

    private final MedicineBatchRepository batchRepository;
    private final MedicineRepository medicineRepository;
    private final StockTransactionRepository stockTransactionRepository;

    public MedicineBatchService(
            MedicineBatchRepository batchRepository,
            MedicineRepository medicineRepository,
            StockTransactionRepository stockTransactionRepository) {

        this.batchRepository = batchRepository;
        this.medicineRepository = medicineRepository;
        this.stockTransactionRepository = stockTransactionRepository;
    }

    public List<MedicineBatch> getAllBatches() {
        return batchRepository.findAll();
    }

    public MedicineBatch getBatchById(UUID id) {

        return batchRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Medicine batch not found"));
    }

    public List<MedicineBatch> getBatchesByMedicine(
            UUID medicineId) {

        return batchRepository
                .findByMedicineMedicineId(medicineId);
    }

    public List<MedicineBatch> getNearExpiryBatches(int days) {

        if (days < 0) {
            throw new IllegalArgumentException(
                    "Days must be zero or greater");
        }

        LocalDate today = LocalDate.now();

        LocalDate endDate =
                today.plusDays(days);

        return batchRepository
                .findByExpiryDateBetweenAndQuantityAvailableGreaterThan(
                        today,
                        endDate,
                        0
                );
    }

    public List<MedicineBatch> getExpiredBatches() {

        LocalDate today = LocalDate.now();

        return batchRepository
                .findByExpiryDateBeforeAndQuantityAvailableGreaterThan(
                        today,
                        0
                );
    }


    public MedicineBatch createBatch(
            UUID medicineId,
            MedicineBatch batch) {

        Medicine medicine =
                medicineRepository.findById(medicineId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Medicine not found"));

        if (!batch.getExpiryDate().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "Expiry date must be in the future");
        }

        if (batchRepository
                .existsByMedicine_MedicineIdAndBatchNumberIgnoreCase(
                        medicineId,
                        batch.getBatchNumber())) {

            throw new IllegalArgumentException(
                    "This batch number already exists for the medicine");
        }

        batch.setBatchId(null);
        batch.setMedicine(medicine);
        batch.setQuantityReceived(0);
        batch.setQuantityAvailable(0);

        if (batch.getCreatedAt() == null) {
            batch.setCreatedAt(LocalDateTime.now());
        }

        return batchRepository.save(batch);
    }

    public MedicineBatch updateBatch(
            UUID id,
            MedicineBatch updatedBatch) {

        MedicineBatch existingBatch =
                batchRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Medicine batch not found"));

        existingBatch.setBatchNumber(
                updatedBatch.getBatchNumber());

        existingBatch.setExpiryDate(
                updatedBatch.getExpiryDate());

        existingBatch.setPurchasePrice(
                updatedBatch.getPurchasePrice());

        existingBatch.setSellingPrice(
                updatedBatch.getSellingPrice());

        return batchRepository.save(existingBatch);
    }

    public void deleteBatch(UUID id) {

        MedicineBatch batch =
                batchRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Medicine batch not found"));

        if (!stockTransactionRepository
                .findByBatchBatchId(id).isEmpty()
                || batch.getQuantityAvailable() > 0) {

            throw new IllegalArgumentException(
                    "A batch with stock or stock history cannot be "
                            + "deleted");
        }

        batchRepository.deleteById(id);
    }
}