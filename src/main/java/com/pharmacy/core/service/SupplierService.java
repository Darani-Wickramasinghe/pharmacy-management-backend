package com.pharmacy.core.service;

import com.pharmacy.core.exception.ResourceNotFoundException;
import com.pharmacy.core.entity.Supplier;
import com.pharmacy.core.repository.SupplierRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class SupplierService {

    private final SupplierRepository supplierRepository;

    public SupplierService(
            SupplierRepository supplierRepository) {

        this.supplierRepository = supplierRepository;
    }

    public List<Supplier> getAllSuppliers() {
        return supplierRepository.findAll();
    }

    public Supplier getSupplierById(UUID id) {

        return supplierRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Supplier not found"));
    }

    public Supplier createSupplier(Supplier supplier) {

        if (supplier.getEmail() != null &&
                supplierRepository.existsByEmail(
                        supplier.getEmail())) {

            throw new RuntimeException(
                    "Supplier email already exists");
        }

        return supplierRepository.save(supplier);
    }

    public Supplier updateSupplier(
            UUID id,
            Supplier updatedSupplier) {

        Supplier existingSupplier =
                supplierRepository.findById(id)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Supplier not found"));

        existingSupplier.setSupplierName(
                updatedSupplier.getSupplierName());

        existingSupplier.setContactPerson(
                updatedSupplier.getContactPerson());

        existingSupplier.setEmail(
                updatedSupplier.getEmail());

        existingSupplier.setPhone(
                updatedSupplier.getPhone());

        existingSupplier.setAddress(
                updatedSupplier.getAddress());

        existingSupplier.setStatus(
                updatedSupplier.getStatus());

        return supplierRepository.save(existingSupplier);
    }

    public void deleteSupplier(UUID id) {

        if (!supplierRepository.existsById(id)) {
            throw new RuntimeException(
                    "Supplier not found");
        }

        supplierRepository.deleteById(id);
    }
}