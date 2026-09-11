package com.pharmacy.core.controller;

import jakarta.validation.Valid;
import com.pharmacy.core.entity.MedicineBatch;
import com.pharmacy.core.service.MedicineBatchService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/medicine-batches")
public class MedicineBatchController {

    private final MedicineBatchService batchService;

    public MedicineBatchController(
            MedicineBatchService batchService) {

        this.batchService = batchService;
    }

    @GetMapping
    public List<MedicineBatch> getAllBatches() {
        return batchService.getAllBatches();
    }

    @GetMapping("/{id}")
    public MedicineBatch getBatchById(
            @PathVariable UUID id) {

        return batchService.getBatchById(id);
    }

    @GetMapping("/medicine/{medicineId}")
    public List<MedicineBatch> getBatchesByMedicine(
            @PathVariable UUID medicineId) {

        return batchService
                .getBatchesByMedicine(medicineId);
    }

    @PostMapping("/medicine/{medicineId}")
    @ResponseStatus(HttpStatus.CREATED)
    public MedicineBatch createBatch(
            @PathVariable UUID medicineId,
            @RequestBody @Valid MedicineBatch batch) {

        return batchService.createBatch(
                medicineId, batch);
    }

    @PutMapping("/{id}")
    public MedicineBatch updateBatch(
            @PathVariable UUID id,
            @RequestBody @Valid MedicineBatch batch) {

        return batchService.updateBatch(id, batch);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBatch(
            @PathVariable UUID id) {

        batchService.deleteBatch(id);
    }
}