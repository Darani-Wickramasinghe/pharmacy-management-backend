package com.pharmacy.core.service;

import com.pharmacy.core.entity.GrnItem;
import com.pharmacy.core.entity.Medicine;
import com.pharmacy.core.entity.MedicineBatch;
import com.pharmacy.core.entity.SaleItem;
import com.pharmacy.core.entity.StockTransaction;
import com.pharmacy.core.entity.User;
import com.pharmacy.core.exception.ResourceNotFoundException;
import com.pharmacy.core.repository.MedicineBatchRepository;
import com.pharmacy.core.repository.MedicineRepository;
import com.pharmacy.core.repository.StockTransactionRepository;
import com.pharmacy.core.repository.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class StockTransactionService {

    private static final Set<String> MANUAL_IN =
            Set.of("ADJUSTMENT_IN");

    private static final Set<String> MANUAL_OUT =
            Set.of("ADJUSTMENT_OUT",
                    "EXPIRED_WRITE_OFF",
                    "DAMAGE_WRITE_OFF");

    @PersistenceContext
    private EntityManager entityManager;

    private final StockTransactionRepository stockTransactionRepository;
    private final MedicineRepository medicineRepository;
    private final MedicineBatchRepository batchRepository;
    private final UserRepository userRepository;

    public StockTransactionService(
            StockTransactionRepository stockTransactionRepository,
            MedicineRepository medicineRepository,
            MedicineBatchRepository batchRepository,
            UserRepository userRepository) {

        this.stockTransactionRepository = stockTransactionRepository;
        this.medicineRepository = medicineRepository;
        this.batchRepository = batchRepository;
        this.userRepository = userRepository;
    }

    public List<StockTransaction> getAllTransactions() {
        return stockTransactionRepository.findAll();
    }

    public StockTransaction getTransactionById(UUID id) {
        return stockTransactionRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Stock transaction not found"));
    }

    public List<StockTransaction> getByMedicine(UUID medicineId) {
        return stockTransactionRepository
                .findByMedicineMedicineId(medicineId);
    }

    public List<StockTransaction> getByBatch(UUID batchId) {
        return stockTransactionRepository
                .findByBatchBatchId(batchId);
    }

    public List<StockTransaction> getByType(String type) {
        return stockTransactionRepository
                .findByTransactionType(type);
    }

    @Transactional
    public StockTransaction recordGrnReceipt(
            GrnItem grnItem,
            User performedBy) {

        int quantity = requirePositive(
                grnItem.getQuantity(), "GRN quantity");

        ensureNotProcessed(
                "GRN_ITEM",
                grnItem.getGrnItemId(),
                "GRN item");

        MedicineBatch batch =
                lockBatch(grnItem.getBatch().getBatchId());

        batch.setQuantityAvailable(
                nz(batch.getQuantityAvailable()) + quantity);

        batch.setQuantityReceived(
                nz(batch.getQuantityReceived()) + quantity);

        batchRepository.save(batch);

        return post(
                grnItem.getMedicine(),
                batch,
                "GRN",
                quantity,
                "GRN_ITEM",
                grnItem.getGrnItemId(),
                performedBy,
                "Stock received through GRN");
    }

    @Transactional
    public StockTransaction recordGrnQuantityChange(
            GrnItem grnItem,
            int oldQuantity,
            int newQuantity,
            User performedBy) {

        int delta = newQuantity - oldQuantity;

        if (delta == 0) {
            return null;
        }

        MedicineBatch batch =
                lockBatch(grnItem.getBatch().getBatchId());

        String type;

        if (delta > 0) {
            type = "ADJUSTMENT_IN";
        } else {
            type = "ADJUSTMENT_OUT";
            ensureAvailable(batch, -delta,
                    "Cannot reduce this GRN item because part of "
                            + "the received stock has already been used");
        }

        batch.setQuantityAvailable(
                nz(batch.getQuantityAvailable()) + delta);

        batch.setQuantityReceived(
                Math.max(0, nz(batch.getQuantityReceived()) + delta));

        batchRepository.save(batch);

        return post(
                grnItem.getMedicine(),
                batch,
                type,
                Math.abs(delta),
                "GRN_ITEM_EDIT",
                grnItem.getGrnItemId(),
                performedBy,
                "GRN item quantity changed from "
                        + oldQuantity + " to " + newQuantity);
    }

    @Transactional
    public StockTransaction recordGrnReversal(
            GrnItem grnItem,
            User performedBy) {

        int quantity = requirePositive(
                grnItem.getQuantity(), "GRN quantity");

        MedicineBatch batch =
                lockBatch(grnItem.getBatch().getBatchId());

        ensureAvailable(batch, quantity,
                "Cannot remove this GRN item because part of "
                        + "the received stock has already been used");

        batch.setQuantityAvailable(
                nz(batch.getQuantityAvailable()) - quantity);

        batch.setQuantityReceived(
                Math.max(0, nz(batch.getQuantityReceived()) - quantity));

        batchRepository.save(batch);

        return post(
                grnItem.getMedicine(),
                batch,
                "GRN_REVERSAL",
                quantity,
                "GRN_ITEM_REVERSAL",
                grnItem.getGrnItemId(),
                performedBy,
                "GRN item removed");
    }

    @Transactional
    public StockTransaction recordSale(
            SaleItem saleItem,
            User performedBy) {

        int quantity = requirePositive(
                saleItem.getQuantity(), "Sale quantity");

        ensureNotProcessed(
                "SALE_ITEM",
                saleItem.getSaleItemId(),
                "sale item");

        MedicineBatch batch =
                lockBatch(saleItem.getBatch().getBatchId());

        if (!batch.getExpiryDate().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "Expired medicine cannot be sold (batch "
                            + batch.getBatchNumber() + ")");
        }

        ensureAvailable(batch, quantity,
                "Insufficient stock available");

        batch.setQuantityAvailable(
                nz(batch.getQuantityAvailable()) - quantity);

        batchRepository.save(batch);

        return post(
                saleItem.getMedicine(),
                batch,
                "SALE",
                quantity,
                "SALE_ITEM",
                saleItem.getSaleItemId(),
                performedBy,
                "Stock deducted for sale");
    }

    @Transactional
    public StockTransaction recordSaleReversal(
            SaleItem saleItem,
            User performedBy,
            String remarks) {

        int quantity = requirePositive(
                saleItem.getQuantity(), "Sale quantity");

        ensureNotProcessed(
                "SALE_ITEM_REVERSAL",
                saleItem.getSaleItemId(),
                "sale item reversal");

        MedicineBatch batch =
                lockBatch(saleItem.getBatch().getBatchId());

        batch.setQuantityAvailable(
                nz(batch.getQuantityAvailable()) + quantity);

        batchRepository.save(batch);

        return post(
                saleItem.getMedicine(),
                batch,
                "SALE_REVERSAL",
                quantity,
                "SALE_ITEM_REVERSAL",
                saleItem.getSaleItemId(),
                performedBy,
                remarks);
    }

    @Transactional
    public StockTransaction createSaleReturnTransaction(
            UUID saleReturnId,
            UUID medicineId,
            UUID batchId,
            Integer quantity,
            UUID performedById) {

        int returnQuantity =
                requirePositive(quantity, "Return quantity");

        ensureNotProcessed(
                "SALE_RETURN",
                saleReturnId,
                "sale return");

        Medicine medicine =
                medicineRepository.findById(medicineId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Medicine not found"));

        User user =
                userRepository.findById(performedById)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "User not found"));

        MedicineBatch batch = lockBatch(batchId);

        batch.setQuantityAvailable(
                nz(batch.getQuantityAvailable()) + returnQuantity);

        batchRepository.save(batch);

        return post(
                medicine,
                batch,
                "SALE_RETURN",
                returnQuantity,
                "SALE_RETURN",
                saleReturnId,
                user,
                "Stock restored from medicine sales return");
    }

    @Transactional
    public StockTransaction createAdjustment(
            UUID batchId,
            String type,
            Integer quantity,
            String reason,
            String performedByUsername) {

        String normalizedType =
                type == null ? "" : type.trim().toUpperCase();

        boolean inbound = MANUAL_IN.contains(normalizedType);
        boolean outbound = MANUAL_OUT.contains(normalizedType);

        if (!inbound && !outbound) {
            throw new IllegalArgumentException(
                    "Invalid adjustment type. Allowed: "
                            + "ADJUSTMENT_IN, ADJUSTMENT_OUT, "
                            + "EXPIRED_WRITE_OFF, DAMAGE_WRITE_OFF");
        }

        int adjustQuantity =
                requirePositive(quantity, "Adjustment quantity");

        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException(
                    "Reason is required");
        }

        User user =
                userRepository.findByUsername(performedByUsername)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "User not found"));

        MedicineBatch batch = lockBatch(batchId);

        if (outbound) {
            ensureAvailable(batch, adjustQuantity,
                    "Adjustment exceeds the available batch quantity");

            batch.setQuantityAvailable(
                    nz(batch.getQuantityAvailable()) - adjustQuantity);
        } else {
            batch.setQuantityAvailable(
                    nz(batch.getQuantityAvailable()) + adjustQuantity);
        }

        batchRepository.save(batch);

        return post(
                batch.getMedicine(),
                batch,
                normalizedType,
                adjustQuantity,
                "STOCK_ADJUSTMENT",
                null,
                user,
                reason.trim());
    }

    private MedicineBatch lockBatch(UUID batchId) {

        MedicineBatch batch =
                batchRepository.findById(batchId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Medicine batch not found"));

        entityManager.flush();
        entityManager.refresh(batch, LockModeType.PESSIMISTIC_WRITE);

        return batch;
    }

    private StockTransaction post(
            Medicine medicine,
            MedicineBatch batch,
            String type,
            int quantity,
            String referenceType,
            UUID referenceId,
            User performedBy,
            String remarks) {

        StockTransaction transaction = new StockTransaction();

        transaction.setMedicine(medicine);
        transaction.setBatch(batch);
        transaction.setTransactionType(type);
        transaction.setQuantity(quantity);
        transaction.setReferenceType(referenceType);
        transaction.setReferenceId(referenceId);
        transaction.setPerformedBy(performedBy);
        transaction.setTransactionDate(LocalDateTime.now());
        transaction.setRemarks(remarks);

        return stockTransactionRepository.save(transaction);
    }

    private void ensureNotProcessed(
            String referenceType,
            UUID referenceId,
            String label) {

        if (referenceId != null &&
                stockTransactionRepository
                        .existsByReferenceTypeAndReferenceId(
                                referenceType,
                                referenceId)) {

            throw new IllegalArgumentException(
                    "Stock transaction already exists for this "
                            + label);
        }
    }

    private void ensureAvailable(
            MedicineBatch batch,
            int quantity,
            String message) {

        if (nz(batch.getQuantityAvailable()) < quantity) {
            throw new IllegalArgumentException(message);
        }
    }

    private int requirePositive(Integer value, String label) {

        if (value == null || value <= 0) {
            throw new IllegalArgumentException(
                    label + " must be greater than zero");
        }

        return value;
    }

    private int nz(Integer value) {
        return value == null ? 0 : value;
    }
}