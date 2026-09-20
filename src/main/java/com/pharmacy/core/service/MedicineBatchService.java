package com.pharmacy.core.service;

import com.pharmacy.core.exception.ResourceNotFoundException;
import com.pharmacy.core.entity.Medicine;
import com.pharmacy.core.entity.MedicineBatch;
import com.pharmacy.core.repository.MedicineBatchRepository;
import com.pharmacy.core.repository.MedicineRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class MedicineBatchService {

    private final MedicineBatchRepository batchRepository;
    private final MedicineRepository medicineRepository;

    public MedicineBatchService(
            MedicineBatchRepository batchRepository,
            MedicineRepository medicineRepository) {

        this.batchRepository = batchRepository;
        this.medicineRepository = medicineRepository;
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

    public MedicineBatch createBatch(
            UUID medicineId,
            MedicineBatch batch) {

        Medicine medicine =
                medicineRepository.findById(medicineId)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Medicine not found"));

        batch.setMedicine(medicine);

        return batchRepository.save(batch);
    }

    public MedicineBatch updateBatch(
            UUID id,
            MedicineBatch updatedBatch) {

        MedicineBatch existingBatch =
                batchRepository.findById(id)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Medicine batch not found"));

        existingBatch.setBatchNumber(
                updatedBatch.getBatchNumber());

        existingBatch.setExpiryDate(
                updatedBatch.getExpiryDate());

        existingBatch.setPurchasePrice(
                updatedBatch.getPurchasePrice());

        existingBatch.setSellingPrice(
                updatedBatch.getSellingPrice());

        existingBatch.setQuantityReceived(
                updatedBatch.getQuantityReceived());

        existingBatch.setQuantityAvailable(
                updatedBatch.getQuantityAvailable());

        return batchRepository.save(existingBatch);
    }

    public void deleteBatch(UUID id) {

        if (!batchRepository.existsById(id)) {
            throw new RuntimeException(
                    "Medicine batch not found");
        }

        batchRepository.deleteById(id);
    }
}