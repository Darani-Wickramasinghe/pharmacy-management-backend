package com.pharmacy.core.service;

import com.pharmacy.core.entity.Grn;
import com.pharmacy.core.entity.GrnItem;
import com.pharmacy.core.entity.Medicine;
import com.pharmacy.core.entity.MedicineBatch;
import com.pharmacy.core.entity.PurchaseOrder;
import com.pharmacy.core.entity.PurchaseOrderItem;
import com.pharmacy.core.exception.ResourceNotFoundException;
import com.pharmacy.core.repository.GrnItemRepository;
import com.pharmacy.core.repository.GrnRepository;
import com.pharmacy.core.repository.MedicineBatchRepository;
import com.pharmacy.core.repository.MedicineRepository;
import com.pharmacy.core.repository.PurchaseOrderItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class GrnItemService {

    private final GrnItemRepository grnItemRepository;
    private final GrnRepository grnRepository;
    private final MedicineRepository medicineRepository;
    private final MedicineBatchRepository batchRepository;
    private final StockTransactionService stockTransactionService;
    private final PurchaseOrderItemRepository purchaseOrderItemRepository;
    private final PurchaseOrderService purchaseOrderService;

    public GrnItemService(
            GrnItemRepository grnItemRepository,
            GrnRepository grnRepository,
            MedicineRepository medicineRepository,
            MedicineBatchRepository batchRepository,
            StockTransactionService stockTransactionService,
            PurchaseOrderItemRepository purchaseOrderItemRepository,
            PurchaseOrderService purchaseOrderService) {

        this.grnItemRepository = grnItemRepository;
        this.grnRepository = grnRepository;
        this.medicineRepository = medicineRepository;
        this.batchRepository = batchRepository;
        this.stockTransactionService = stockTransactionService;
        this.purchaseOrderItemRepository = purchaseOrderItemRepository;
        this.purchaseOrderService = purchaseOrderService;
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

    @Transactional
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

        if (!batch.getMedicine().getMedicineId()
                .equals(medicine.getMedicineId())) {

            throw new IllegalArgumentException(
                    "Batch does not belong to the selected medicine");
        }

        validateItem(item.getQuantity(), item.getUnitCost());

        checkAgainstPurchaseOrder(
                grn, medicineId, item.getQuantity(), 0);

        item.setGrnItemId(null);
        item.setGrn(grn);
        item.setMedicine(medicine);
        item.setBatch(batch);
        item.setTotalCost(
                item.getUnitCost().multiply(
                        BigDecimal.valueOf(item.getQuantity())));

        GrnItem savedItem = grnItemRepository.save(item);

        stockTransactionService.recordGrnReceipt(
                savedItem,
                grn.getReceivedBy());

        refreshGrnTotal(grn);

        purchaseOrderService.refreshReceiptStatus(
                grn.getPurchaseOrder());

        return savedItem;
    }

    @Transactional
    public GrnItem updateItem(
            UUID id,
            GrnItem updatedItem) {

        GrnItem existingItem =
                grnItemRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "GRN item not found"));

        validateItem(
                updatedItem.getQuantity(),
                updatedItem.getUnitCost());

        Grn grn = existingItem.getGrn();

        int oldQuantity = existingItem.getQuantity();
        int newQuantity = updatedItem.getQuantity();

        checkAgainstPurchaseOrder(
                grn,
                existingItem.getMedicine().getMedicineId(),
                newQuantity,
                oldQuantity);

        stockTransactionService.recordGrnQuantityChange(
                existingItem,
                oldQuantity,
                newQuantity,
                grn.getReceivedBy());

        existingItem.setQuantity(newQuantity);
        existingItem.setUnitCost(updatedItem.getUnitCost());
        existingItem.setTotalCost(
                updatedItem.getUnitCost().multiply(
                        BigDecimal.valueOf(newQuantity)));

        GrnItem saved = grnItemRepository.save(existingItem);

        refreshGrnTotal(grn);

        purchaseOrderService.refreshReceiptStatus(
                grn.getPurchaseOrder());

        return saved;
    }

    @Transactional
    public void deleteItem(UUID id) {

        GrnItem existingItem =
                grnItemRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "GRN item not found"));

        Grn grn = existingItem.getGrn();

        stockTransactionService.recordGrnReversal(
                existingItem,
                grn.getReceivedBy());

        grnItemRepository.delete(existingItem);

        refreshGrnTotal(grn);

        purchaseOrderService.refreshReceiptStatus(
                grn.getPurchaseOrder());
    }

    private void checkAgainstPurchaseOrder(
            Grn grn,
            UUID medicineId,
            int newQuantity,
            int alreadyCounted) {

        PurchaseOrder purchaseOrder = grn.getPurchaseOrder();

        if (purchaseOrder == null) {
            return;
        }

        PurchaseOrderItem orderItem = purchaseOrderItemRepository
                .findByPurchaseOrderPurchaseOrderId(
                        purchaseOrder.getPurchaseOrderId())
                .stream()
                .filter(poi -> poi.getMedicine().getMedicineId()
                        .equals(medicineId))
                .findFirst()
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "This medicine is not on purchase order "
                                        + purchaseOrder.getOrderNumber()));

        long receivedElsewhere =
                purchaseOrderService.getReceivedQuantity(
                        purchaseOrder.getPurchaseOrderId(),
                        medicineId)
                        - alreadyCounted;

        if (receivedElsewhere + newQuantity > orderItem.getQuantity()) {

            throw new IllegalArgumentException(
                    "Received quantity exceeds the ordered quantity ("
                            + orderItem.getQuantity() + ", already received "
                            + receivedElsewhere + ")");
        }
    }

    private void validateItem(Integer quantity, BigDecimal unitCost) {

        if (quantity == null || quantity <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be greater than zero");
        }

        if (unitCost == null ||
                unitCost.compareTo(BigDecimal.ZERO) < 0) {

            throw new IllegalArgumentException(
                    "Unit cost must be zero or greater");
        }
    }

    private void refreshGrnTotal(Grn grn) {

        BigDecimal total =
                grnItemRepository.findByGrnGrnId(grn.getGrnId())
                        .stream()
                        .map(GrnItem::getTotalCost)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);

        grn.setTotalAmount(total);

        grnRepository.save(grn);
    }
}