package com.pharmacy.core.service;

import com.pharmacy.core.exception.ResourceNotFoundException;
import com.pharmacy.core.entity.Medicine;
import com.pharmacy.core.repository.MedicineRepository;
import org.springframework.stereotype.Service;
import com.pharmacy.core.repository.MedicineBatchRepository;
import com.pharmacy.core.dto.StockViewResponse;

import java.util.Map;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;

@Service
public class MedicineService {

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

    public List<Medicine> getLowStockMedicines() {

        List<Object[]> stockResults =
                medicineBatchRepository.findTotalStockByMedicine();

        Map<UUID, Integer> stockMap = new HashMap<>();

        for (Object[] result : stockResults) {

            UUID medicineId = (UUID) result[0];

            Number quantity =
                    (Number) result[1];

            stockMap.put(
                    medicineId,
                    quantity == null ? 0 : quantity.intValue()
            );
        }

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

        List<Object[]> stockResults =
                medicineBatchRepository.findTotalStockByMedicine();

        Map<UUID, Integer> stockMap = new HashMap<>();

        for (Object[] result : stockResults) {
            UUID medicineId = (UUID) result[0];
            Number quantity = (Number) result[1];

            stockMap.put(
                    medicineId,
                    quantity == null ? 0 : quantity.intValue()
            );
        }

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
                                new  RuntimeException(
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
}