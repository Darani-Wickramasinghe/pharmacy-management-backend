package com.pharmacy.core.service;

import com.pharmacy.core.entity.SaleItem;
import com.pharmacy.core.entity.SaleReturn;
import com.pharmacy.core.entity.User;
import com.pharmacy.core.exception.ResourceNotFoundException;
import com.pharmacy.core.repository.SaleItemRepository;
import com.pharmacy.core.repository.SaleReturnRepository;
import com.pharmacy.core.repository.UserRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class SaleReturnService {

    private final SaleReturnRepository saleReturnRepository;
    private final SaleItemRepository saleItemRepository;
    private final UserRepository userRepository;
    private final StockTransactionService stockTransactionService;

    public SaleReturnService(
            SaleReturnRepository saleReturnRepository,
            SaleItemRepository saleItemRepository,
            UserRepository userRepository,
            StockTransactionService stockTransactionService) {

        this.saleReturnRepository = saleReturnRepository;
        this.saleItemRepository = saleItemRepository;
        this.userRepository = userRepository;
        this.stockTransactionService = stockTransactionService;
    }

    public List<SaleReturn> getReturnsBySaleItem(UUID saleItemId) {

        return saleReturnRepository
                .findBySaleItemSaleItemId(saleItemId);
    }

    @Transactional
    public SaleReturn createReturn(
            UUID saleItemId,
            Integer quantity,
            String reason,
            UUID returnedById) {

        if (quantity == null || quantity <= 0) {
            throw new IllegalArgumentException(
                    "Return quantity must be greater than zero");
        }

        SaleItem saleItem =
                saleItemRepository.findById(saleItemId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Sale item not found"));

        if (!"COMPLETED".equalsIgnoreCase(
                saleItem.getSale().getStatus())) {

            throw new IllegalArgumentException(
                    "Only completed sales can be returned");
        }

        User returnedBy =
                userRepository.findById(returnedById)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "User not found"));

        int alreadyReturned =
                saleReturnRepository
                        .findBySaleItemSaleItemId(saleItemId)
                        .stream()
                        .mapToInt(SaleReturn::getQuantity)
                        .sum();

        int remainingQuantity =
                saleItem.getQuantity() - alreadyReturned;

        if (quantity > remainingQuantity) {
            throw new IllegalArgumentException(
                    "Return quantity exceeds remaining sold quantity");
        }

        if (saleItem.getBatch() == null) {
            throw new IllegalArgumentException(
                    "Sale item batch is required");
        }

        SaleReturn saleReturn = new SaleReturn();

        saleReturn.setSaleItem(saleItem);
        saleReturn.setQuantity(quantity);
        saleReturn.setReason(reason);
        saleReturn.setReturnedBy(returnedBy);
        saleReturn.setReturnDate(LocalDateTime.now());

        SaleReturn savedReturn =
                saleReturnRepository.save(saleReturn);

        stockTransactionService.createSaleReturnTransaction(
                savedReturn.getReturnId(),
                saleItem.getMedicine().getMedicineId(),
                saleItem.getBatch().getBatchId(),
                quantity,
                returnedById
        );

        return savedReturn;
    }
}