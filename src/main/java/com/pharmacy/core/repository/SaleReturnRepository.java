package com.pharmacy.core.repository;

import com.pharmacy.core.entity.SaleReturn;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SaleReturnRepository
        extends JpaRepository<SaleReturn, UUID> {

    List<SaleReturn> findBySaleItemSaleItemId(UUID saleItemId);
}