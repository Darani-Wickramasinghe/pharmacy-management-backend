package com.pharmacy.core.service;

import com.pharmacy.core.exception.ResourceNotFoundException;
import com.pharmacy.core.entity.Medicine;
import com.pharmacy.core.entity.MedicineBatch;
import com.pharmacy.core.entity.Sale;
import com.pharmacy.core.entity.SaleItem;
import com.pharmacy.core.repository.MedicineBatchRepository;
import com.pharmacy.core.repository.MedicineRepository;
import com.pharmacy.core.repository.SaleItemRepository;
import com.pharmacy.core.repository.SaleRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class SaleItemService {

    private final SaleItemRepository saleItemRepository;
    private final SaleRepository saleRepository;
    private final MedicineRepository medicineRepository;
    private final MedicineBatchRepository batchRepository;

    public SaleItemService(
            SaleItemRepository saleItemRepository,
            SaleRepository saleRepository,
            MedicineRepository medicineRepository,
            MedicineBatchRepository batchRepository) {

        this.saleItemRepository = saleItemRepository;
        this.saleRepository = saleRepository;
        this.medicineRepository = medicineRepository;
        this.batchRepository = batchRepository;
    }

    public List<SaleItem> getAllItems() {
        return saleItemRepository.findAll();
    }

    public SaleItem getItemById(UUID id) {
        return saleItemRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Sale item not found"));
    }

    public List<SaleItem> getItemsBySale(UUID saleId) {
        return saleItemRepository
                .findBySaleSaleId(saleId);
    }

    public List<SaleItem> getItemsByMedicine(UUID medicineId) {
        return saleItemRepository
                .findByMedicineMedicineId(medicineId);
    }

    public List<SaleItem> getItemsByBatch(UUID batchId) {
        return saleItemRepository
                .findByBatchBatchId(batchId);
    }

    @Transactional
    public SaleItem createItem(
            UUID saleId,
            UUID medicineId,
            UUID batchId,
            SaleItem item) {

        Sale sale =
                saleRepository.findById(saleId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Sale not found"));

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

        if (!batch.getMedicine()
                .getMedicineId()
                .equals(medicine.getMedicineId())) {

            throw new RuntimeException(
                    "Batch does not belong to the selected medicine");
        }

        if (item.getQuantity() == null ||
                item.getQuantity() <= 0) {

            throw new RuntimeException(
                    "Sale quantity must be greater than zero");
        }

        if (item.getUnitPrice() == null ||
                item.getUnitPrice()
                        .compareTo(BigDecimal.ZERO) < 0) {

            throw new RuntimeException(
                    "Unit price must be zero or greater");
        }

        if (item.getUnitCost() == null ||
                item.getUnitCost()
                        .compareTo(BigDecimal.ZERO) < 0) {

            throw new RuntimeException(
                    "Unit cost must be zero or greater");
        }

        if (item.getDiscount() == null ||
                item.getDiscount()
                        .compareTo(BigDecimal.ZERO) < 0) {

            throw new RuntimeException(
                    "Discount must be zero or greater");
        }

        if (batch.getQuantityAvailable() <
                item.getQuantity()) {

            throw new RuntimeException(
                    "Insufficient stock available");
        }

        BigDecimal grossAmount =
                item.getUnitPrice()
                        .multiply(
                                BigDecimal.valueOf(
                                        item.getQuantity()));

        BigDecimal totalPrice =
                grossAmount.subtract(
                        item.getDiscount());

        if (totalPrice.compareTo(BigDecimal.ZERO) < 0) {

            throw new RuntimeException(
                    "Total price cannot be negative");
        }

        item.setSale(sale);
        item.setMedicine(medicine);
        item.setBatch(batch);
        item.setTotalPrice(totalPrice);

        // Reduce available stock after successful validation
        batch.setQuantityAvailable(
                batch.getQuantityAvailable() - item.getQuantity()
        );

        batchRepository.save(batch);

        return saleItemRepository.save(item);
    }

    @Transactional
    public SaleItem updateItem(
            UUID id,
            SaleItem updatedItem) {

        SaleItem existingItem =
                saleItemRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Sale item not found"));

        if (updatedItem.getQuantity() == null ||
                updatedItem.getQuantity() <= 0) {

            throw new RuntimeException(
                    "Sale quantity must be greater than zero");
        }

        if (updatedItem.getUnitPrice() == null ||
                updatedItem.getUnitPrice()
                        .compareTo(BigDecimal.ZERO) < 0) {

            throw new RuntimeException(
                    "Unit price must be zero or greater");
        }

        if (updatedItem.getUnitCost() == null ||
                updatedItem.getUnitCost()
                        .compareTo(BigDecimal.ZERO) < 0) {

            throw new RuntimeException(
                    "Unit cost must be zero or greater");
        }

        if (updatedItem.getDiscount() == null ||
                updatedItem.getDiscount()
                        .compareTo(BigDecimal.ZERO) < 0) {

            throw new RuntimeException(
                    "Discount must be zero or greater");
        }

        BigDecimal grossAmount =
                updatedItem.getUnitPrice()
                        .multiply(
                                BigDecimal.valueOf(
                                        updatedItem.getQuantity()));

        BigDecimal totalPrice =
                grossAmount.subtract(
                        updatedItem.getDiscount());

        if (totalPrice.compareTo(BigDecimal.ZERO) < 0) {

            throw new RuntimeException(
                    "Total price cannot be negative");
        }

        MedicineBatch batch = existingItem.getBatch();

        int oldQuantity = existingItem.getQuantity();
        int newQuantity = updatedItem.getQuantity();

        int quantityDifference =
                newQuantity - oldQuantity;

        if (quantityDifference > 0 &&
                batch.getQuantityAvailable() <
                        quantityDifference) {

            throw new RuntimeException(
                    "Insufficient stock available");
        }

        batch.setQuantityAvailable(
                batch.getQuantityAvailable() -
                        quantityDifference
        );

        batchRepository.save(batch);

        existingItem.setQuantity(newQuantity);
        existingItem.setUnitPrice(
                updatedItem.getUnitPrice());
        existingItem.setUnitCost(
                updatedItem.getUnitCost());
        existingItem.setDiscount(
                updatedItem.getDiscount());
        existingItem.setTotalPrice(totalPrice);

        return saleItemRepository.save(existingItem);
    }

    @Transactional
    public void deleteItem(UUID id) {

        SaleItem existingItem =
                saleItemRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Sale item not found"));

        MedicineBatch batch = existingItem.getBatch();

        batch.setQuantityAvailable(
                batch.getQuantityAvailable() +
                        existingItem.getQuantity()
        );

        batchRepository.save(batch);

        saleItemRepository.delete(existingItem);
    }
}