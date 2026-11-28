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
import com.pharmacy.core.client.NotificationClient;
import com.pharmacy.core.entity.User;
import com.pharmacy.core.repository.UserRepository;
import java.util.Arrays;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.time.LocalDate;

@Service
public class SaleItemService {

    private final SaleItemRepository saleItemRepository;
    private final SaleRepository saleRepository;
    private final MedicineRepository medicineRepository;
    private final MedicineBatchRepository batchRepository;
    private final NotificationClient notificationClient;
    private final UserRepository userRepository;
    private final SaleService saleService;

    public SaleItemService(
            SaleItemRepository saleItemRepository,
            SaleRepository saleRepository,
            MedicineRepository medicineRepository,
            MedicineBatchRepository batchRepository,
            NotificationClient notificationClient,
            UserRepository userRepository,
            SaleService saleService) {

        this.saleItemRepository = saleItemRepository;
        this.saleRepository = saleRepository;
        this.medicineRepository = medicineRepository;
        this.batchRepository = batchRepository;
        this.notificationClient = notificationClient;
        this.userRepository = userRepository;
        this.saleService = saleService;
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

        MedicineBatch requestedBatch = batchRepository.findById(batchId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Medicine batch not found"));

        if (!requestedBatch.getMedicine().getMedicineId()
                .equals(medicine.getMedicineId())) {
            throw new IllegalArgumentException(
                    "Batch does not belong to the selected medicine");
        }

        if (item.getQuantity() == null || item.getQuantity() <= 0) {
            throw new IllegalArgumentException(
                    "Sale quantity must be greater than zero");
        }

        if (item.getUnitPrice() == null ||
                item.getUnitPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "Unit price must be zero or greater");
        }

        if (item.getUnitCost() == null ||
                item.getUnitCost().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "Unit cost must be zero or greater");
        }

        if (item.getDiscount() == null ||
                item.getDiscount().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "Discount must be zero or greater");
        }

        BigDecimal grossAmount = item.getUnitPrice()
                .multiply(BigDecimal.valueOf(item.getQuantity()));

        if (item.getDiscount().compareTo(grossAmount) > 0) {
            throw new IllegalArgumentException(
                    "Discount cannot exceed the gross amount");
        }

        LocalDate today = LocalDate.now();

        List<MedicineBatch> eligibleBatches = batchRepository
                .findByMedicine_MedicineIdAndExpiryDateAfterAndQuantityAvailableGreaterThanOrderByExpiryDateAscBatchIdAsc(
                        medicineId,
                        today,
                        0
                );

        if (eligibleBatches.isEmpty()) {
            throw new IllegalArgumentException(
                    "No eligible stock available for this medicine");
        }

        MedicineBatch earliestBatch = eligibleBatches.get(0);

        if (!earliestBatch.getBatchId().equals(batchId)) {
            throw new IllegalArgumentException(
                    "Please sell from the batch with the earliest expiry date: "
                            + earliestBatch.getBatchNumber());
        }

        int requestedQuantity = item.getQuantity();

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

        int previousTotalStock = batchRepository
                .findTotalStockByMedicine()
                .stream()
                .filter(result -> result[0].equals(medicine.getMedicineId()))
                .mapToInt(result -> ((Number) result[1]).intValue())
                .findFirst()
                .orElse(0);

        List<SaleItem> savedItems = new java.util.ArrayList<>();

        int remainingQuantity = requestedQuantity;
        BigDecimal remainingDiscount = item.getDiscount();

        UUID lineGroupId = UUID.randomUUID();

        for (int i = 0; i < eligibleBatches.size() && remainingQuantity > 0; i++) {

            MedicineBatch currentBatch = eligibleBatches.get(i);

            int allocatedQuantity = Math.min(
                    remainingQuantity,
                    currentBatch.getQuantityAvailable()
            );

            BigDecimal allocatedDiscount;

            if (allocatedQuantity == remainingQuantity) {
                allocatedDiscount = remainingDiscount;
            } else {
                allocatedDiscount = item.getDiscount()
                        .multiply(BigDecimal.valueOf(allocatedQuantity))
                        .divide(
                                BigDecimal.valueOf(requestedQuantity),
                                2,
                                java.math.RoundingMode.HALF_UP
                        );

                if (allocatedDiscount.compareTo(remainingDiscount) > 0) {
                    allocatedDiscount = remainingDiscount;
                }
            }

            BigDecimal allocatedGrossAmount = item.getUnitPrice()
                    .multiply(BigDecimal.valueOf(allocatedQuantity));

            BigDecimal allocatedTotalPrice =
                    allocatedGrossAmount.subtract(allocatedDiscount);

            if (allocatedTotalPrice.compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException(
                        "Total price cannot be negative");
            }

            currentBatch.setQuantityAvailable(
                    currentBatch.getQuantityAvailable() - allocatedQuantity
            );

            batchRepository.save(currentBatch);

            SaleItem newItem = new SaleItem();
            newItem.setSale(sale);
            newItem.setMedicine(medicine);
            newItem.setBatch(currentBatch);
            newItem.setQuantity(allocatedQuantity);
            newItem.setUnitPrice(item.getUnitPrice());
            newItem.setUnitCost(item.getUnitCost());
            newItem.setDiscount(allocatedDiscount);
            newItem.setTotalPrice(allocatedTotalPrice);
            newItem.setLineGroupId(lineGroupId);

            savedItems.add(saleItemRepository.save(newItem));

            remainingQuantity -= allocatedQuantity;
            remainingDiscount = remainingDiscount.subtract(allocatedDiscount);
        }

        sendLowStockNotification(medicine, previousTotalStock);

        saleService.calculateSaleTotal(saleId);

        return savedItems;
    }

    @Transactional
    public void deleteItem(UUID id) {

        SaleItem existingItem = saleItemRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Sale item not found"));
        validateSaleIsEditable(existingItem.getSale());

        UUID lineGroupId = existingItem.getLineGroupId();

        List<SaleItem> groupedItems;

        if (lineGroupId == null) {
            // Existing records without a group ID are individual sale lines.
            groupedItems = new java.util.ArrayList<>();
            groupedItems.add(existingItem);
        } else {
            groupedItems = saleItemRepository
                    .findByLineGroupIdOrderByBatch_ExpiryDateAsc(lineGroupId);
        }

        if (groupedItems.isEmpty()) {
            throw new ResourceNotFoundException(
                    "Sale item group not found");
        }

        // Restore stock to every original batch.
        for (SaleItem groupedItem : groupedItems) {

            MedicineBatch batch = groupedItem.getBatch();

            batch.setQuantityAvailable(
                    batch.getQuantityAvailable() + groupedItem.getQuantity()
            );

            batchRepository.save(batch);
        }

        // Delete all rows belonging to this sale line.
        saleItemRepository.deleteAll(groupedItems);

        saleService.calculateSaleTotal(
                existingItem.getSale().getSaleId()
        );
    }

    @Transactional
    public SaleItem updateItem(UUID id, SaleItem updatedItem) {

        SaleItem existingItem = saleItemRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Sale item not found"));

        if (updatedItem.getQuantity() == null ||
                updatedItem.getQuantity() <= 0) {
            throw new IllegalArgumentException(
                    "Sale quantity must be greater than zero");
        }

        if (updatedItem.getUnitPrice() == null ||
                updatedItem.getUnitPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "Unit price must be zero or greater");
        }

        if (updatedItem.getUnitCost() == null ||
                updatedItem.getUnitCost().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "Unit cost must be zero or greater");
        }

        if (updatedItem.getDiscount() == null ||
                updatedItem.getDiscount().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "Discount must be zero or greater");
        }

        BigDecimal grossAmount = updatedItem.getUnitPrice()
                .multiply(BigDecimal.valueOf(updatedItem.getQuantity()));

        if (updatedItem.getDiscount().compareTo(grossAmount) > 0) {
            throw new IllegalArgumentException(
                    "Discount cannot exceed the gross amount");
        }

        BigDecimal totalPrice = grossAmount.subtract(updatedItem.getDiscount());

        UUID lineGroupId = existingItem.getLineGroupId();

        List<SaleItem> groupedItems;

        if (lineGroupId == null) {
            // Existing records without a group ID are treated as individual lines.
            groupedItems = new java.util.ArrayList<>();
            groupedItems.add(existingItem);
            lineGroupId = UUID.randomUUID();
        } else {
            groupedItems = saleItemRepository
                    .findByLineGroupIdOrderByBatch_ExpiryDateAsc(lineGroupId);
        }

        if (groupedItems.isEmpty()) {
            throw new ResourceNotFoundException(
                    "Sale item group not found");
        }

        Sale sale = existingItem.getSale();
        validateSaleIsEditable(sale);
        Medicine medicine = existingItem.getMedicine();

        int oldGroupQuantity = groupedItems.stream()
                .mapToInt(SaleItem::getQuantity)
                .sum();

        int previousTotalStock = batchRepository
                .findTotalStockByMedicine()
                .stream()
                .filter(result -> result[0].equals(medicine.getMedicineId()))
                .mapToInt(result -> ((Number) result[1]).intValue())
                .findFirst()
                .orElse(0) + oldGroupQuantity;

        // Restore all quantities to their original batches.
        for (SaleItem groupedItem : groupedItems) {
            MedicineBatch oldBatch = groupedItem.getBatch();

            oldBatch.setQuantityAvailable(
                    oldBatch.getQuantityAvailable() + groupedItem.getQuantity()
            );

            batchRepository.save(oldBatch);
        }

        batchRepository.flush();

        // Get eligible batches in FEFO order.
        List<MedicineBatch> eligibleBatches = batchRepository
                .findByMedicine_MedicineIdAndExpiryDateAfterAndQuantityAvailableGreaterThanOrderByExpiryDateAscBatchIdAsc(
                        medicine.getMedicineId(),
                        LocalDate.now(),
                        0
                );

        int requestedQuantity = updatedItem.getQuantity();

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

        int remainingQuantity = requestedQuantity;
        BigDecimal remainingDiscount = updatedItem.getDiscount();

        List<SaleItem> savedItems = new java.util.ArrayList<>();

        for (int i = 0; i < eligibleBatches.size() && remainingQuantity > 0; i++) {

            MedicineBatch currentBatch = eligibleBatches.get(i);

            int allocatedQuantity = Math.min(
                    remainingQuantity,
                    currentBatch.getQuantityAvailable()
            );

            BigDecimal allocatedDiscount;

            if (allocatedQuantity == remainingQuantity) {
                allocatedDiscount = remainingDiscount;
            } else {
                allocatedDiscount = updatedItem.getDiscount()
                        .multiply(BigDecimal.valueOf(allocatedQuantity))
                        .divide(
                                BigDecimal.valueOf(requestedQuantity),
                                2,
                                java.math.RoundingMode.HALF_UP
                        );

                if (allocatedDiscount.compareTo(remainingDiscount) > 0) {
                    allocatedDiscount = remainingDiscount;
                }
            }

            BigDecimal allocatedGross = updatedItem.getUnitPrice()
                    .multiply(BigDecimal.valueOf(allocatedQuantity));

            BigDecimal allocatedTotal = allocatedGross
                    .subtract(allocatedDiscount);

            if (allocatedTotal.compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException(
                        "Total price cannot be negative");
            }

            currentBatch.setQuantityAvailable(
                    currentBatch.getQuantityAvailable() - allocatedQuantity
            );

            batchRepository.save(currentBatch);

            SaleItem saleItem;

            if (i < groupedItems.size()) {
                // Reuse an existing row when possible.
                saleItem = groupedItems.get(i);
            } else {
                // Create another row if more batches are required.
                saleItem = new SaleItem();
            }

            saleItem.setLineGroupId(lineGroupId);
            saleItem.setSale(sale);
            saleItem.setMedicine(medicine);
            saleItem.setBatch(currentBatch);
            saleItem.setQuantity(allocatedQuantity);
            saleItem.setUnitPrice(updatedItem.getUnitPrice());
            saleItem.setUnitCost(updatedItem.getUnitCost());
            saleItem.setDiscount(allocatedDiscount);
            saleItem.setTotalPrice(allocatedTotal);

            savedItems.add(saleItemRepository.save(saleItem));

            remainingQuantity -= allocatedQuantity;
            remainingDiscount = remainingDiscount.subtract(allocatedDiscount);
        }

        // Delete any old rows that are no longer needed.
        if (groupedItems.size() > savedItems.size()) {
            for (int i = savedItems.size(); i < groupedItems.size(); i++) {
                saleItemRepository.delete(groupedItems.get(i));
            }
        }

        sendLowStockNotification(medicine, previousTotalStock);

        saleService.calculateSaleTotal(sale.getSaleId());

        return savedItems.get(0);
    }

    private void sendLowStockNotification(Medicine medicine,
                                          int previousTotalStock) {

        int totalStock = batchRepository
                .findTotalStockByMedicine()
                .stream()
                .filter(result -> result[0].equals(medicine.getMedicineId()))
                .mapToInt(result -> ((Number) result[1]).intValue())
                .findFirst()
                .orElse(0);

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