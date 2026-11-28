package com.pharmacy.core.controller;

import com.pharmacy.core.dto.MedicineSearchResult;
import com.pharmacy.core.dto.StockViewResponse;
import com.pharmacy.core.entity.Medicine;
import com.pharmacy.core.service.MedicineService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/medicines")
public class MedicineController {

    private final MedicineService medicineService;

    public MedicineController(MedicineService medicineService) {
        this.medicineService = medicineService;
    }

    @GetMapping
    public List<Medicine> getAllMedicines() {

        return medicineService.getAllMedicines();
    }

    @GetMapping("/search")
    public List<Medicine> searchMedicines(
            @RequestParam String name) {

        return medicineService.searchMedicines(name);
    }

    // Billing-screen search for ADMIN, PHARMACIST and CASHIER.
    // Open to the cashier in SecurityConfig.
    @GetMapping("/pos-search")
    public List<MedicineSearchResult> searchForSale(
            @RequestParam String name) {

        return medicineService.searchForSale(name);
    }

    @GetMapping("/low-stock")
    public List<Medicine> getLowStockMedicines() {

        return medicineService.getLowStockMedicines();
    }

    @GetMapping("/stock-view")
    public List<StockViewResponse> getStockView() {

        return medicineService.getStockView();
    }

    @GetMapping("/{id}")
    public Medicine getMedicineById(
            @PathVariable UUID id) {

        return medicineService.getMedicineById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Medicine createMedicine(
            @RequestBody @Valid Medicine medicine) {

        return medicineService.createMedicine(medicine);
    }

    @PutMapping("/{id}")
    public Medicine updateMedicine(
            @PathVariable UUID id,
            @RequestBody @Valid Medicine medicine) {

        return medicineService.updateMedicine(
                id, medicine);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMedicine(
            @PathVariable UUID id) {

        medicineService.deleteMedicine(id);
    }
}