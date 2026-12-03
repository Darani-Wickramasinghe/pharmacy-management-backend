package com.pharmacy.core.repository;

import com.pharmacy.core.entity.GrnItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface GrnItemRepository
        extends JpaRepository<GrnItem, UUID> {

    List<GrnItem> findByGrnGrnId(UUID grnId);

    List<GrnItem> findByMedicineMedicineId(UUID medicineId);

    @Query("""
            SELECT SUM(i.quantity)
            FROM GrnItem i
            WHERE i.grn.purchaseOrder.purchaseOrderId = :purchaseOrderId
              AND i.medicine.medicineId = :medicineId
            """)
    Long sumReceivedQuantity(
            @Param("purchaseOrderId") UUID purchaseOrderId,
            @Param("medicineId") UUID medicineId);
}
