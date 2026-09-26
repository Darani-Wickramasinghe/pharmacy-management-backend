package com.pharmacy.core.service;

import com.pharmacy.core.exception.ResourceNotFoundException;
import com.pharmacy.core.entity.Medicine;
import com.pharmacy.core.repository.MedicineRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class MedicineService {

    private final MedicineRepository medicineRepository;

    public MedicineService(MedicineRepository medicineRepository) {

        this.medicineRepository = medicineRepository;
    }

    public List<Medicine> getAllMedicines() {

        return medicineRepository.findAll();
    }

    public List<Medicine> searchMedicines(String medicineName) {
        return medicineRepository
                .findByMedicineNameContainingIgnoreCase(medicineName);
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