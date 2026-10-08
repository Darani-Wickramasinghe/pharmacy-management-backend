package com.pharmacy.core.service;

import com.pharmacy.core.exception.ResourceNotFoundException;
import com.pharmacy.core.entity.MedicineCategory;
import com.pharmacy.core.repository.MedicineCategoryRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class MedicineCategoryService {

    private final MedicineCategoryRepository categoryRepository;

    public MedicineCategoryService(
            MedicineCategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    public List<MedicineCategory> getAllCategories() {
        return categoryRepository.findAll();
    }

    public MedicineCategory getCategoryById(UUID id) {
        return categoryRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Category not found"));
    }

    public MedicineCategory createCategory(
            MedicineCategory category) {

        if (categoryRepository.existsByCategoryName(
                category.getCategoryName())) {

            throw new RuntimeException(
                    "Category already exists");
        }

        return categoryRepository.save(category);
    }

    public void deleteCategory(UUID id) {
        categoryRepository.deleteById(id);
    }
}