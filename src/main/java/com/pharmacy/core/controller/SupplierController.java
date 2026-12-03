package com.pharmacy.core.controller;

import com.pharmacy.core.entity.Supplier;
import com.pharmacy.core.service.SupplierService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/suppliers")
public class SupplierController {

    private final SupplierService supplierService;

    public SupplierController(
            SupplierService supplierService) {

        this.supplierService = supplierService;
    }

    @GetMapping
    public List<Supplier> getAllSuppliers() {
        return supplierService.getAllSuppliers();
    }

    @GetMapping("/{id}")
    public Supplier getSupplierById(
            @PathVariable UUID id) {

        return supplierService.getSupplierById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Supplier createSupplier(
            @RequestBody @Valid Supplier supplier) {

        return supplierService.createSupplier(supplier);
    }

    @PutMapping("/{id}")
    public Supplier updateSupplier(
            @PathVariable UUID id,
            @RequestBody @Valid Supplier supplier) {

        return supplierService.updateSupplier(
                id, supplier);
    }

    @PutMapping("/{id}/user/{userId}")
    public Supplier linkUser(
            @PathVariable UUID id,
            @PathVariable UUID userId) {

        return supplierService.linkUser(id, userId);
    }

    @DeleteMapping("/{id}/user")
    public Supplier unlinkUser(
            @PathVariable UUID id) {

        return supplierService.unlinkUser(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSupplier(
            @PathVariable UUID id) {

        supplierService.deleteSupplier(id);
    }
}