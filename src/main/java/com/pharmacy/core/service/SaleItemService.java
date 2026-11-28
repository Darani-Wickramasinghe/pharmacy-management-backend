package com.pharmacy.core.service;

import com.pharmacy.core.client.NotificationClient;
import com.pharmacy.core.entity.Medicine;
import com.pharmacy.core.entity.MedicineBatch;
import com.pharmacy.core.entity.Sale;
import com.pharmacy.core.entity.SaleItem;
import com.pharmacy.core.entity.User;
import com.pharmacy.core.exception.ResourceNotFoundException;
import com.pharmacy.core.repository.MedicineBatchRepository;
import com.pharmacy.core.repository.MedicineRepository;
import com.pharmacy.core.repository.SaleItemRepository;
import com.pharmacy.core.repository.SaleRepository;
import com.pharmacy.core.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Service
public class SaleItemService {

    private final SaleItemRepository saleItemRepository;
    private final SaleRepository saleRepository;
    private final MedicineRepository medicineRepository;
    private final MedicineBatchRepository batchRepository;
    private final NotificationClient notificationClient;
    private final UserRepository userRepository;
    private final SaleService saleService;
    private final StockTransactionService stockTransactionService;

    public SaleItemService(
            SaleItemRepository saleItemRepository,
            SaleRepository saleRepository,
            MedicineRepository medicineRepository,
            MedicineBatchRepository batchRepository,
            NotificationClient notificationClient,
            UserRepository userRepository,
            SaleService saleService,
            StockTransactionService stockTransactionService) {

        this.saleItemRepository = saleItemRepository;
        this.saleRepository = saleRepository;
        this.medicineRepository = medicineRepository;
        this.batchRepository = batchRepository;
        this.notificationClient = notificationClient;
        this.userRepository = userRepository;
        this.saleService = saleService;
        this.stockTransactionService = stockTransactionService;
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
    public List<SaleItem> createItem(
            UUID saleId,
            UUID medicineId,
            UUID batchId,
            SaleItem item) {

        Sale sale = saleRepository.findById(saleId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Sale not found"));
        validateSaleIsEditable(sale);

        Medicine medicine = medicineRepository.findById(medicineId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Medicine not found"));

        validateRequest(item.getQuantity(), item.getDiscount());

        // Locks the sellable batches (FEFO order) until the transaction
        // ends, so nobody else can sell the same units meanwhile.
        List<MedicineBatch> eligibleBatches = batchRepository
                .findEligibleBatchesForUpdate(
                        medicineId,
                        LocalDate.now());

        if (eligibleBatches.isEmpty()) {
            throw new IllegalArgumentException(
                    "No eligible stock available for this medicine");
        }

        MedicineBatch earliestBatch = eligibleBatches.get(0);

        if (!earliestBatch.getBatchId().equals(batchId)) {

            MedicineBatch requestedBatch =
                    batchRepository.findById(batchId)
                            .orElseThrow(() ->
                                    new ResourceNotFoundException(
                                            "Medicine batch not found"));

            if (!requestedBatch.getMedicine().getMedicineId()
                    .equals(medicineId)) {
                throw new IllegalArgumentException(
                        "Batch does not belong to the selected medicine");
            }

            throw new IllegalArgumentException(
                    "Please sell from the batch with the earliest expiry date: "
                            + earliestBatch.getBatchNumber());
        }

        int previousTotalStock = getSellableStock(medicineId);

        List<SaleItem> savedItems = allocateStock(
                sale,
                medicine,
                eligibleBatches,
                item.getQuantity(),
                item.getDiscount(),
                UUID.randomUUID());

        sendLowStockNotification(medicine, previousTotalStock);

        saleService.calculateSaleTotal(saleId);

        return savedItems;
    }

    @Transactional
    public void deleteItem(UUID id) {

        SaleItem existingItem = saleItemRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Sale item not found"));

        Sale sale = existingItem.getSale();
        validateSaleIsEditable(sale);

        List<SaleItem> groupedItems = loadLineGroup(existingItem);

        // Puts the stock back and records a SALE_REVERSAL for each row.
        for (SaleItem groupedItem : groupedItems) {
            stockTransactionService.recordSaleReversal(
                    groupedItem,
                    sale.getCashier(),
                    "Sale item removed from pending sale");
        }

        saleItemRepository.deleteAll(groupedItems);

        saleService.calculateSaleTotal(sale.getSaleId());
    }

    // Editing a line reverses the old allocation and sells the new
    // quantity again from the earliest-expiry batches. The sale item rows
    // get new ids because the old ones are replaced.
    @Transactional
    public SaleItem updateItem(UUID id, SaleItem updatedItem) {

        SaleItem existingItem = saleItemRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Sale item not found"));

        Sale sale = existingItem.getSale();
        validateSaleIsEditable(sale);

        validateRequest(
                updatedItem.getQuantity(),
                updatedItem.getDiscount());

        Medicine medicine = existingItem.getMedicine();

        List<SaleItem> groupedItems = loadLineGroup(existingItem);

        int oldGroupQuantity = groupedItems.stream()
                .mapToInt(SaleItem::getQuantity)
                .sum();

        int previousTotalStock =
                getSellableStock(medicine.getMedicineId())
                        + oldGroupQuantity;

        for (SaleItem groupedItem : groupedItems) {
            stockTransactionService.recordSaleReversal(
                    groupedItem,
                    sale.getCashier(),
                    "Sale item edited");
        }

        saleItemRepository.deleteAll(groupedItems);
        saleItemRepository.flush();

        List<MedicineBatch> eligibleBatches = batchRepository
                .findEligibleBatchesForUpdate(
                        medicine.getMedicineId(),
                        LocalDate.now());

        if (eligibleBatches.isEmpty()) {
            throw new IllegalArgumentException(
                    "No eligible stock available for this medicine");
        }

        List<SaleItem> savedItems = allocateStock(
                sale,
                medicine,
                eligibleBatches,
                updatedItem.getQuantity(),
                updatedItem.getDiscount(),
                UUID.randomUUID());

        sendLowStockNotification(medicine, previousTotalStock);

        saleService.calculateSaleTotal(sale.getSaleId());

        return savedItems.get(0);
    }

    // ------------------------------------------------------------------
    // Internals
    // ------------------------------------------------------------------

    // Splits the requested quantity across batches (earliest expiry first).
    // Price and cost always come from the batch itself, so a client cannot
    // send a fake cost or price.
    private List<SaleItem> allocateStock(
            Sale sale,
            Medicine medicine,
            List<MedicineBatch> eligibleBatches,
            int requestedQuantity,
            BigDecimal requestedDiscount,
            UUID lineGroupId) {

        int totalEligibleStock = eligibleBatches.stream()
                .mapToInt(MedicineBatch::getQuantityAvailable)
                .sum();

        if (totalEligibleStock < requestedQuantity) {
            throw new IllegalArgumentException(
                    "Insufficient eligible stock. Available: "
                            + totalEligibleStock
                            + ", requested: "
                            + requestedQuantity);
        }

        User performedBy = sale.getCashier();

        List<SaleItem> savedItems = new ArrayList<>();

        int remainingQuantity = requestedQuantity;
        BigDecimal remainingDiscount = requestedDiscount;

        for (int i = 0;
             i < eligibleBatches.size() && remainingQuantity > 0;
             i++) {

            MedicineBatch currentBatch = eligibleBatches.get(i);

            int allocatedQuantity = Math.min(
                    remainingQuantity,
                    currentBatch.getQuantityAvailable());

            BigDecimal allocatedDiscount;

            if (allocatedQuantity == remainingQuantity) {
                allocatedDiscount = remainingDiscount;
            } else {
                allocatedDiscount = requestedDiscount
                        .multiply(BigDecimal.valueOf(allocatedQuantity))
                        .divide(
                                BigDecimal.valueOf(requestedQuantity),
                                2,
                                RoundingMode.HALF_UP);

                if (allocatedDiscount.compareTo(remainingDiscount) > 0) {
                    allocatedDiscount = remainingDiscount;
                }
            }

            BigDecimal unitPrice = currentBatch.getSellingPrice();

            BigDecimal allocatedGross = unitPrice
                    .multiply(BigDecimal.valueOf(allocatedQuantity));

            BigDecimal allocatedTotal =
                    allocatedGross.subtract(allocatedDiscount);

            if (allocatedTotal.compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException(
                        "Discount cannot exceed the gross amount");
            }

            SaleItem newItem = new SaleItem();
            newItem.setLineGroupId(lineGroupId);
            newItem.setSale(sale);
            newItem.setMedicine(medicine);
            newItem.setBatch(currentBatch);
            newItem.setQuantity(allocatedQuantity);
            newItem.setUnitPrice(unitPrice);
            newItem.setUnitCost(currentBatch.getPurchasePrice());
            newItem.setDiscount(allocatedDiscount);
            newItem.setTotalPrice(allocatedTotal);

            SaleItem savedItem = saleItemRepository.save(newItem);

            // Reduces the batch quantity and writes the SALE transaction.
            stockTransactionService.recordSale(savedItem, performedBy);

            savedItems.add(savedItem);

            remainingQuantity -= allocatedQuantity;
            remainingDiscount =
                    remainingDiscount.subtract(allocatedDiscount);
        }

        return savedItems;
    }

    private List<SaleItem> loadLineGroup(SaleItem existingItem) {

        UUID lineGroupId = existingItem.getLineGroupId();

        if (lineGroupId == null) {
            // Older rows without a group id are individual lines.
            List<SaleItem> single = new ArrayList<>();
            single.add(existingItem);
            return single;
        }

        List<SaleItem> groupedItems = saleItemRepository
                .findByLineGroupIdOrderByBatch_ExpiryDateAsc(lineGroupId);

        if (groupedItems.isEmpty()) {
            throw new ResourceNotFoundException(
                    "Sale item group not found");
        }

        return groupedItems;
    }

    private void validateRequest(
            Integer quantity,
            BigDecimal discount) {

        if (quantity == null || quantity <= 0) {
            throw new IllegalArgumentException(
                    "Sale quantity must be greater than zero");
        }

        if (discount == null ||
                discount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "Discount must be zero or greater");
        }
    }

    // Expired batches are not counted as available stock.
    private int getSellableStock(UUID medicineId) {

        Long total = batchRepository.sumSellableStockByMedicine(
                medicineId,
                LocalDate.now());

        return total == null ? 0 : total.intValue();
    }

    private void sendLowStockNotification(Medicine medicine,
                                          int previousTotalStock) {

        int totalStock = getSellableStock(medicine.getMedicineId());

        if (previousTotalStock <= medicine.getReorderLevel()
                || totalStock > medicine.getReorderLevel()) {
            return;
        }

        List<User> recipients =
                userRepository.findActiveNotificationRecipients(
                        Arrays.asList("admin", "pharmacist"),
                        "active"
                );

        for (User user : recipients) {
            notificationClient.sendNotification(
                    user.getUserId(),
                    "LOW_STOCK",
                    "Low Stock Alert",
                    medicine.getMedicineName()
                            + " has low stock. Current quantity: "
                            + totalStock
                            + ", reorder level: "
                            + medicine.getReorderLevel(),
                    "HIGH"
            );
        }
    }

    private void validateSaleIsEditable(Sale sale) {
        if ("COMPLETED".equalsIgnoreCase(sale.getStatus())) {
            throw new IllegalArgumentException(
                    "Cannot modify items of a completed sale"
            );
        }
    }
}