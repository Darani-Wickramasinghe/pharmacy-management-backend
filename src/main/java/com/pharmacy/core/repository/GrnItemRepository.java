package com.pharmacy.core.repository;

import com.pharmacy.core.entity.GrnItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface GrnItemRepository
        extends JpaRepository<GrnItem, UUID> {

    List<GrnItem> findByGrnGrnId(UUID grnId);

    List<GrnItem> findByMedicineMedicineId(UUID medicineId);
}