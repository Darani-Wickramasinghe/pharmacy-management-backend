package com.pharmacy.core.service;

import com.pharmacy.core.dto.MedicineSearchResult;
import com.pharmacy.core.dto.StockViewResponse;
import com.pharmacy.core.entity.Medicine;
import com.pharmacy.core.entity.MedicineBatch;
import com.pharmacy.core.exception.ResourceNotFoundException;
import com.pharmacy.core.repository.MedicineBatchRepository;
import com.pharmacy.core.repository.MedicineRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class MedicineService {

    private static final int POS_SEARCH_LIMIT = 25;

    private final MedicineRepository medicineRepository;
    private final MedicineBatchRepository medicineBatchRepository;

    public MedicineService(
            MedicineRepository medicineRepository,
            MedicineBatchRepository medicineBatchRepository) {

        this.medicineRepository = medicineRepository;
        this.medicineBatchRepository = medicineBatchRepository;
    }

    public List<Medicine> getAllMedicines() {

        return medicineRepository.findAll();
    }

    public List<Medicine> searchMedicines(String medicineName) {
        return medicineRepository
                .findByMedicineNameContainingIgnoreCase(medicineName);
    }

    public List<MedicineSearchResult> searchForSale(String name) {

        if (name == null || name.isBlank()) {
            return List.of();
        }

        LocalDate today = LocalDate.now();

        return medicineRepository
                .findByMedicineNameContainingIgnoreCase(name.trim())
                .stream()
                .limit(POS_SEARCH_LIMIT)
                .map(medicine -> {

                    List<MedicineBatch> eligibleBatches =
                            medicineBatchRepository
                                    .findByMedicine_MedicineIdAndExpiryDateAfterAndQuantityAvailableGreaterThanOrderByExpiryDateAscBatchIdAsc(
                                            medicine.getMedicineId(),
                                            today,
                                            0
                                    );

                    int availableQuantity = eligibleBatches.stream()
                            .mapToInt(MedicineBatch::getQuantityAvailable)
                            .sum();

                    MedicineBatch nextBatch =
                            eligibleBatches.isEmpty()
                                    ? null
                                    : eligibleBatches.get(0);

                    return new MedicineSearchResult(
                            medicine.getMedicineId(),
                            medicine.getMedicineName(),
                            medicine.getGenericName(),
                            medicine.getBarcode(),
                            medicine.getUnit(),
                            medicine.getStatus(),
                            availableQuantity,
                            nextBatch == null
                                    ? null : nextBatch.getBatchId(),
                            nextBatch == null
                                    ? null : nextBatch.getBatchNumber(),
                            nextBatch == null
                                    ? null : nextBatch.getExpiryDate(),
                            nextBatch == null
                                    ? null : nextBatch.getSellingPrice()
                    );
                })
                .toList();
    }

    // Expired batches are not counted as available stock.
    public List<Medicine> getLowStockMedicines() {

        Map<UUID, Integer> stockMap = getSellableStockMap();

        return medicineRepository.findAll()
                .stream()
                .filter(medicine -> {

                    int currentStock =
                            stockMap.getOrDefault(
                                    medicine.getMedicineId(),
                                    0
                            );

                    return currentStock <=
                            medicine.getReorderLevel();
                })
                .toList();
    }

    public List<StockViewResponse> getStockView() {

        Map<UUID, Integer> stockMap = getSellableStockMap();

        return medicineRepository.findAll()
                .stream()
                .map(medicine -> new StockViewResponse(
                        medicine.getMedicineId(),
                        medicine.getMedicineName(),
                        stockMap.getOrDefault(
                                medicine.getMedicineId(),
                                0
                        )
                ))
                .toList();
    }

    public Medicine getMedicineById(UUID id) {
        return medicineRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Medicine not found"));
    }

    public Medicine createMedicine(Medicine medicine) {

        if (medicine.getBarcode() != null &&
                medicineRepository.existsByBarcode(
                        medicine.getBarcode())) {

            throw new RuntimeException(
                    "Barcode already exists");
        }

        return medicineRepository.save(medicine);
    }

    public Medicine updateMedicine(
            UUID id,
            Medicine updatedMedicine) {

        Medicine existingMedicine =
                medicineRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Medicine not found"));

        existingMedicine.setMedicineName(
                updatedMedicine.getMedicineName());

        existingMedicine.setGenericName(
                updatedMedicine.getGenericName());

        existingMedicine.setBarcode(
                updatedMedicine.getBarcode());

        existingMedicine.setUnit(
                updatedMedicine.getUnit());

        existingMedicine.setReorderLevel(
                updatedMedicine.getReorderLevel());

        existingMedicine.setStatus(
                updatedMedicine.getStatus());

        existingMedicine.setCategory(
                updatedMedicine.getCategory());

        return medicineRepository.save(existingMedicine);
    }

    public void deleteMedicine(UUID id) {
        medicineRepository.deleteById(id);
    }

    private Map<UUID, Integer> getSellableStockMap() {

        List<Object[]> stockResults =
                medicineBatchRepository
                        .findSellableStockByMedicine(LocalDate.now());

        Map<UUID, Integer> stockMap = new HashMap<>();

        for (Object[] result : stockResults) {

            UUID medicineId = (UUID) result[0];

            Number quantity = (Number) result[1];

            stockMap.put(
                    medicineId,
                    quantity == null ? 0 : quantity.intValue()
            );
        }

        return stockMap;
    }
}