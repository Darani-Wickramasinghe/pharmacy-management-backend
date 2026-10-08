package com.pharmacy.core.service;

import com.pharmacy.core.exception.ResourceNotFoundException;
import com.pharmacy.core.entity.*;
import com.pharmacy.core.repository.*;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class StockTransactionService {

    private final StockTransactionRepository stockTransactionRepository;
    private final MedicineRepository medicineRepository;
    private final MedicineBatchRepository batchRepository;
    private final UserRepository userRepository;
    private final GrnItemRepository grnItemRepository;

    public StockTransactionService(
            StockTransactionRepository stockTransactionRepository,
            MedicineRepository medicineRepository,
            MedicineBatchRepository batchRepository,
            UserRepository userRepository,
            GrnItemRepository grnItemRepository) {

        this.stockTransactionRepository = stockTransactionRepository;
        this.medicineRepository = medicineRepository;
        this.batchRepository = batchRepository;
        this.userRepository = userRepository;
        this.grnItemRepository = grnItemRepository;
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
    public StockTransaction createGrnTransaction(
            UUID grnItemId,
            UUID performedById) {

        // Check whether this GRN item already created
        // a stock transaction
        boolean alreadyProcessed =
                stockTransactionRepository
                        .existsByReferenceTypeAndReferenceId(
                                "GRN_ITEM",
                                grnItemId
                        );

        if (alreadyProcessed) {
            throw new RuntimeException(
                    "Stock transaction already exists for this GRN item"
            );
        }

        GrnItem grnItem =
                grnItemRepository.findById(grnItemId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "GRN item not found"));

        User user =
                userRepository.findById(performedById)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "User not found"));

        Medicine medicine = grnItem.getMedicine();

        MedicineBatch batch = grnItem.getBatch();

        Integer quantity = grnItem.getQuantity();

        if (quantity == null || quantity <= 0) {
            throw new RuntimeException(
                    "GRN quantity must be greater than zero"
            );
        }

        // Increase available stock
        batch.setQuantityAvailable(
                batch.getQuantityAvailable() + quantity
        );

        batchRepository.save(batch);

        // Create stock transaction
        StockTransaction transaction =
                new StockTransaction();

        transaction.setMedicine(medicine);
        transaction.setBatch(batch);

        // GRN increases stock
        transaction.setTransactionType("GRN");

        transaction.setQuantity(quantity);

        transaction.setReferenceType("GRN_ITEM");

        transaction.setReferenceId(grnItemId);

        transaction.setPerformedBy(user);

        transaction.setTransactionDate(
                LocalDateTime.now()
        );

        transaction.setRemarks(
                "Stock received through GRN"
        );

        return stockTransactionRepository.save(transaction);
    }

    @Transactional
    public StockTransaction createSaleTransaction(
            UUID medicineId,
            UUID batchId,
            Integer quantity,
            UUID saleItemId,
            UUID performedById) {

        // Validate quantity
        if (quantity == null || quantity <= 0) {
            throw new RuntimeException(
                    "Sale quantity must be greater than zero"
            );
        }

        // Prevent duplicate sale transaction
        boolean alreadyProcessed =
                stockTransactionRepository
                        .existsByReferenceTypeAndReferenceId(
                                "SALE_ITEM",
                                saleItemId
                        );

        if (alreadyProcessed) {
            throw new RuntimeException(
                    "Stock transaction already exists for this sale item"
            );
        }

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

        User user =
                userRepository.findById(performedById)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "User not found"));

        // Check available stock
        if (batch.getQuantityAvailable() < quantity) {
            throw new RuntimeException(
                    "Insufficient stock available"
            );
        }

        // Decrease available stock
        batch.setQuantityAvailable(
                batch.getQuantityAvailable() - quantity
        );

        batchRepository.save(batch);

        // Create stock transaction
        StockTransaction transaction =
                new StockTransaction();

        transaction.setMedicine(medicine);

        transaction.setBatch(batch);

        // SALE decreases stock
        transaction.setTransactionType("SALE");

        // Store sale quantity as negative
        transaction.setQuantity(-quantity);

        transaction.setReferenceType("SALE_ITEM");

        transaction.setReferenceId(saleItemId);

        transaction.setPerformedBy(user);

        transaction.setTransactionDate(
                LocalDateTime.now()
        );

        transaction.setRemarks(
                "Stock deducted for sale"
        );

        return stockTransactionRepository.save(transaction);
    }

    @Transactional
    public StockTransaction createSaleReturnTransaction(
            UUID saleReturnId,
            UUID medicineId,
            UUID batchId,
            Integer quantity,
            UUID performedById) {

        if (quantity == null || quantity <= 0) {
            throw new RuntimeException(
                    "Return quantity must be greater than zero"
            );
        }

        boolean alreadyProcessed =
                stockTransactionRepository
                        .existsByReferenceTypeAndReferenceId(
                                "SALE_RETURN",
                                saleReturnId
                        );

        if (alreadyProcessed) {
            throw new RuntimeException(
                    "Stock transaction already exists for this sale return"
            );
        }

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

        User user =
                userRepository.findById(performedById)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "User not found"));

        // Return increases available stock
        batch.setQuantityAvailable(
                batch.getQuantityAvailable() + quantity
        );

        batchRepository.save(batch);

        StockTransaction transaction =
                new StockTransaction();

        transaction.setMedicine(medicine);
        transaction.setBatch(batch);

        // SALE_RETURN increases stock
        transaction.setTransactionType("SALE_RETURN");

        transaction.setQuantity(quantity);

        transaction.setReferenceType("SALE_RETURN");

        transaction.setReferenceId(saleReturnId);

        transaction.setPerformedBy(user);

        transaction.setTransactionDate(
                LocalDateTime.now()
        );

        transaction.setRemarks(
                "Stock restored from medicine sales return"
        );

        return stockTransactionRepository.save(transaction);
    }
}