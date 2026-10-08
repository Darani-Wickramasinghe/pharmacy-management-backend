package com.pharmacy.core.repository;

import com.pharmacy.core.entity.Sale;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface SaleRepository
        extends JpaRepository<Sale, UUID> {

    List<Sale> findByCashierUserId(UUID cashierId);

    List<Sale> findByStatus(String status);

    boolean existsByInvoiceNumber(String invoiceNumber);

    List<Sale> findBySaleDateBetweenAndStatus(
            LocalDateTime start,
            LocalDateTime end,
            String status);
}