package com.pharmacy.core.repository;

import com.pharmacy.core.entity.Supplier;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SupplierRepository
        extends JpaRepository<Supplier, UUID> {

    List<Supplier> findBySupplierNameContainingIgnoreCase(
            String supplierName);

    boolean existsByEmail(String email);

    Optional<Supplier> findByUserUserId(UUID userId);

    boolean existsByUserUserId(UUID userId);
}