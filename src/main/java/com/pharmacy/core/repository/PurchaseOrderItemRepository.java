package com.pharmacy.core.repository;

import com.pharmacy.core.entity.PurchaseOrderItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PurchaseOrderItemRepository
        extends JpaRepository<PurchaseOrderItem, UUID> {

    List<PurchaseOrderItem> findByPurchaseOrderPurchaseOrderId(
            UUID purchaseOrderId);
}