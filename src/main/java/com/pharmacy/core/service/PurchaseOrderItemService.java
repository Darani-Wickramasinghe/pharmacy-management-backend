package com.pharmacy.core.service;

import com.pharmacy.core.entity.Medicine;
import com.pharmacy.core.entity.PurchaseOrder;
import com.pharmacy.core.entity.PurchaseOrderItem;
import com.pharmacy.core.exception.ResourceNotFoundException;
import com.pharmacy.core.repository.MedicineRepository;
import com.pharmacy.core.repository.PurchaseOrderItemRepository;
import com.pharmacy.core.repository.PurchaseOrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class PurchaseOrderItemService {

    private final PurchaseOrderItemRepository itemRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final MedicineRepository medicineRepository;
    private final PurchaseOrderService purchaseOrderService;

    public PurchaseOrderItemService(
            PurchaseOrderItemRepository itemRepository,
            PurchaseOrderRepository purchaseOrderRepository,
            MedicineRepository medicineRepository,
            PurchaseOrderService purchaseOrderService) {

        this.itemRepository = itemRepository;
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.medicineRepository = medicineRepository;
        this.purchaseOrderService = purchaseOrderService;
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

    @Transactional
    public PurchaseOrderItem createItem(
            UUID purchaseOrderId,
            UUID medicineId,
            PurchaseOrderItem item) {

        PurchaseOrder purchaseOrder =
                purchaseOrderRepository.findById(purchaseOrderId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Purchase order not found"));

        requireDraft(purchaseOrder);

        Medicine medicine =
                medicineRepository.findById(medicineId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Medicine not found"));

        boolean alreadyOnOrder = itemRepository
                .findByPurchaseOrderPurchaseOrderId(purchaseOrderId)
                .stream()
                .anyMatch(existing -> existing.getMedicine()
                        .getMedicineId().equals(medicineId));

        if (alreadyOnOrder) {
            throw new IllegalArgumentException(
                    "This medicine is already on the purchase order. "
                            + "Edit its quantity instead.");
        }

        item.setOrderItemId(null);
        item.setPurchaseOrder(purchaseOrder);
        item.setMedicine(medicine);
        item.setTotalPrice(
                item.getUnitPrice().multiply(
                        BigDecimal.valueOf(item.getQuantity())));

        PurchaseOrderItem saved = itemRepository.save(item);

        purchaseOrderService.recalculateTotal(purchaseOrder);

        return saved;
    }

    @Transactional
    public PurchaseOrderItem updateItem(
            UUID id,
            PurchaseOrderItem updatedItem) {

        PurchaseOrderItem existingItem =
                itemRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Purchase order item not found"));

        PurchaseOrder purchaseOrder = existingItem.getPurchaseOrder();

        requireDraft(purchaseOrder);

        existingItem.setQuantity(updatedItem.getQuantity());
        existingItem.setUnitPrice(updatedItem.getUnitPrice());
        existingItem.setTotalPrice(
                updatedItem.getUnitPrice().multiply(
                        BigDecimal.valueOf(updatedItem.getQuantity())));

        PurchaseOrderItem saved = itemRepository.save(existingItem);

        purchaseOrderService.recalculateTotal(purchaseOrder);

        return saved;
    }

    @Transactional
    public void deleteItem(UUID id) {

        PurchaseOrderItem item = itemRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Purchase order item not found"));

        PurchaseOrder purchaseOrder = item.getPurchaseOrder();

        requireDraft(purchaseOrder);

        itemRepository.delete(item);

        purchaseOrderService.recalculateTotal(purchaseOrder);
    }

    private void requireDraft(PurchaseOrder purchaseOrder) {

        if (!PurchaseOrderService.PENDING
                .equalsIgnoreCase(purchaseOrder.getStatus())) {

            throw new IllegalArgumentException(
                    "Items can only be changed on a draft purchase order "
                            + "(current status: "
                            + purchaseOrder.getStatus() + ")");
        }
    }
}