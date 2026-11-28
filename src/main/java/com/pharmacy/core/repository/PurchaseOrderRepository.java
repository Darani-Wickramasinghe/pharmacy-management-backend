package com.pharmacy.core.repository;

import com.pharmacy.core.entity.PurchaseOrder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PurchaseOrderRepository
        extends JpaRepository<PurchaseOrder, UUID> {

    Optional<PurchaseOrder> findByOrderNumber(String orderNumber);

    boolean existsByOrderNumber(String orderNumber);

    List<PurchaseOrder> findBySupplierSupplierIdAndStatusNotOrderByOrderDateDesc(
            UUID supplierId,
            String status);
}
