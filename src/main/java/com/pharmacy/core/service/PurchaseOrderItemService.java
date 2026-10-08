package com.pharmacy.core.service;

import com.pharmacy.core.exception.ResourceNotFoundException;
import com.pharmacy.core.entity.Medicine;
import com.pharmacy.core.entity.PurchaseOrder;
import com.pharmacy.core.entity.PurchaseOrderItem;
import com.pharmacy.core.repository.MedicineRepository;
import com.pharmacy.core.repository.PurchaseOrderItemRepository;
import com.pharmacy.core.repository.PurchaseOrderRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class PurchaseOrderItemService {

    private final PurchaseOrderItemRepository itemRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final MedicineRepository medicineRepository;

    public PurchaseOrderItemService(
            PurchaseOrderItemRepository itemRepository,
            PurchaseOrderRepository purchaseOrderRepository,
            MedicineRepository medicineRepository) {

        this.itemRepository = itemRepository;
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.medicineRepository = medicineRepository;
    }

    public List<PurchaseOrderItem> getAllItems() {
        return itemRepository.findAll();
    }

    public List<PurchaseOrderItem> getItemsByPurchaseOrder(
            UUID purchaseOrderId) {

        return itemRepository
                .findByPurchaseOrderPurchaseOrderId(
                        purchaseOrderId);
    }

    public PurchaseOrderItem getItemById(UUID id) {

        return itemRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Purchase order item not found"));
    }

    public PurchaseOrderItem createItem(
            UUID purchaseOrderId,
            UUID medicineId,
            PurchaseOrderItem item) {

        PurchaseOrder purchaseOrder =
                purchaseOrderRepository.findById(
                                purchaseOrderId)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Purchase order not found"));

        Medicine medicine =
                medicineRepository.findById(medicineId)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Medicine not found"));

        item.setPurchaseOrder(purchaseOrder);
        item.setMedicine(medicine);

        BigDecimal total =
                item.getUnitPrice()
                        .multiply(
                                BigDecimal.valueOf(
                                        item.getQuantity()));

        item.setTotalPrice(total);

        return itemRepository.save(item);
    }

    public PurchaseOrderItem updateItem(
            UUID id,
            PurchaseOrderItem updatedItem) {

        PurchaseOrderItem existingItem =
                itemRepository.findById(id)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Purchase order item not found"));

        existingItem.setQuantity(
                updatedItem.getQuantity());

        existingItem.setUnitPrice(
                updatedItem.getUnitPrice());

        BigDecimal total =
                updatedItem.getUnitPrice()
                        .multiply(
                                BigDecimal.valueOf(
                                        updatedItem.getQuantity()));

        existingItem.setTotalPrice(total);

        return itemRepository.save(existingItem);
    }

    public void deleteItem(UUID id) {

        if (!itemRepository.existsById(id)) {
            throw new RuntimeException(
                    "Purchase order item not found");
        }

        itemRepository.deleteById(id);
    }
}