package com.pharmacy.core.controller;

import jakarta.validation.Valid;
import com.pharmacy.core.entity.MedicineCategory;
import com.pharmacy.core.service.MedicineCategoryService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/medicine-categories")
public class MedicineCategoryController {

    private final MedicineCategoryService categoryService;

    public MedicineCategoryController(
            MedicineCategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    public List<MedicineCategory> getAllCategories() {
        return categoryService.getAllCategories();
    }

    @GetMapping("/{id}")
    public MedicineCategory getCategoryById(
            @PathVariable UUID id) {

        return categoryService.getCategoryById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MedicineCategory createCategory(
            @RequestBody @Valid MedicineCategory category) {

        return categoryService.createCategory(category);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCategory(@PathVariable UUID id) {
        categoryService.deleteCategory(id);
    }
}