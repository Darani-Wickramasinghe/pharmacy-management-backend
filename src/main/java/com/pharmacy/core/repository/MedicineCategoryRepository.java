package com.pharmacy.core.repository;

import com.pharmacy.core.entity.MedicineCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface MedicineCategoryRepository
        extends JpaRepository<MedicineCategory, UUID> {

    boolean existsByCategoryName(String categoryName);
}