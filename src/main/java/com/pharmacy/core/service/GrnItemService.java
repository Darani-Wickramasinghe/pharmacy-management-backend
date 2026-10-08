package com.pharmacy.core.service;

import com.pharmacy.core.exception.ResourceNotFoundException;
import com.pharmacy.core.entity.Grn;
import com.pharmacy.core.entity.GrnItem;
import com.pharmacy.core.entity.Medicine;
import com.pharmacy.core.entity.MedicineBatch;
import com.pharmacy.core.repository.GrnItemRepository;
import com.pharmacy.core.repository.GrnRepository;
import com.pharmacy.core.repository.MedicineBatchRepository;
import com.pharmacy.core.repository.MedicineRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class GrnItemService {

    private final GrnItemRepository grnItemRepository;
    private final GrnRepository grnRepository;
    private final MedicineRepository medicineRepository;
    private final MedicineBatchRepository batchRepository;

    public GrnItemService(
            GrnItemRepository grnItemRepository,
            GrnRepository grnRepository,
            MedicineRepository medicineRepository,
            MedicineBatchRepository batchRepository) {

        this.grnItemRepository = grnItemRepository;
        this.grnRepository = grnRepository;
        this.medicineRepository = medicineRepository;
        this.batchRepository = batchRepository;
    }

    public List<GrnItem> getAllItems() {

        return grnItemRepository.findAll();
    }

    public List<GrnItem> getItemsByGrn(UUID grnId) {

        return grnItemRepository.findByGrnGrnId(grnId);
    }

    public GrnItem getItemById(UUID id) {

        return grnItemRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "GRN item not found"));
    }

    public GrnItem createItem(
            UUID grnId,
            UUID medicineId,
            UUID batchId,
            GrnItem item) {

        Grn grn =
                grnRepository.findById(grnId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "GRN not found"));

        Medicine medicine =
                medicineRepository.findById(medicineId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Medicine not found"));

        MedicineBatch batch =
                batchRepository.findById(batchId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Medicine batch not found"));

        item.setGrn(grn);
        item.setMedicine(medicine);
        item.setBatch(batch);

        BigDecimal total =
                item.getUnitCost()
                        .multiply(
                                BigDecimal.valueOf(
                                        item.getQuantity()));

        item.setTotalCost(total);

        int currentQuantity =
                batch.getQuantityAvailable() == null
                        ? 0
                        : batch.getQuantityAvailable();

        batch.setQuantityAvailable(
                currentQuantity + item.getQuantity()
        );

        batchRepository.save(batch);

        return grnItemRepository.save(item);
    }

    public GrnItem updateItem(
            UUID id,
            GrnItem updatedItem) {

        GrnItem existingItem =
                grnItemRepository.findById(id)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "GRN item not found"));

        existingItem.setQuantity(
                updatedItem.getQuantity());

        existingItem.setUnitCost(
                updatedItem.getUnitCost());

        BigDecimal total =
                updatedItem.getUnitCost()
                        .multiply(
                                BigDecimal.valueOf(
                                        updatedItem.getQuantity()));

        existingItem.setTotalCost(total);

        return grnItemRepository.save(existingItem);
    }

    public void deleteItem(UUID id) {

        if (!grnItemRepository.existsById(id)) {
            throw new RuntimeException(
                    "GRN item not found");
        }

        grnItemRepository.deleteById(id);
    }
}