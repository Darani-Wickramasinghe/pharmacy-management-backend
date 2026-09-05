package com.pharmacy.core.repository;

import com.pharmacy.core.entity.Grn;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface GrnRepository extends JpaRepository<Grn, UUID> {

    Optional<Grn> findByGrnNumber(String grnNumber);
}