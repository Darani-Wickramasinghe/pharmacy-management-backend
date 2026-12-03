package com.pharmacy.core.service;

import com.pharmacy.core.entity.Supplier;
import com.pharmacy.core.entity.User;
import com.pharmacy.core.exception.ResourceNotFoundException;
import com.pharmacy.core.repository.SupplierRepository;
import com.pharmacy.core.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class SupplierService {

    private final SupplierRepository supplierRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;
    private final CurrentUserService currentUserService;

    public SupplierService(
            SupplierRepository supplierRepository,
            UserRepository userRepository,
            AuditLogService auditLogService,
            CurrentUserService currentUserService) {

        this.supplierRepository = supplierRepository;
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
        this.currentUserService = currentUserService;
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
            throw new IllegalArgumentException(
                    "Supplier email already exists");
        }

        supplier.setSupplierId(null);

        supplier.setUser(null);

        if (supplier.getCreatedAt() == null) {
            supplier.setCreatedAt(LocalDateTime.now());
        }

        return supplierRepository.save(supplier);
    }

    public Supplier updateSupplier(
            UUID id,
            Supplier updatedSupplier) {

        Supplier existingSupplier =
                supplierRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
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

    @Transactional
    public Supplier linkUser(UUID supplierId, UUID userId) {

        Supplier supplier = getSupplierById(supplierId);

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        if (user.getRole() == null
                || !"SUPPLIER".equalsIgnoreCase(
                user.getRole().getRoleName())) {

            throw new IllegalArgumentException(
                    "Only a user with the SUPPLIER role can be linked "
                            + "to a supplier");
        }

        supplierRepository.findByUserUserId(userId)
                .filter(other ->
                        !other.getSupplierId().equals(supplierId))
                .ifPresent(other -> {
                    throw new IllegalArgumentException(
                            "This user is already linked to supplier "
                                    + other.getSupplierName());
                });

        supplier.setUser(user);

        Supplier saved = supplierRepository.save(supplier);

        auditLogService.log(
                currentUserService.getCurrentUser(),
                "SUPPLIER_USER_LINKED",
                "Supplier",
                supplierId,
                "Linked user " + user.getUsername());

        return saved;
    }

    @Transactional
    public Supplier unlinkUser(UUID supplierId) {

        Supplier supplier = getSupplierById(supplierId);

        supplier.setUser(null);

        Supplier saved = supplierRepository.save(supplier);

        auditLogService.log(
                currentUserService.getCurrentUser(),
                "SUPPLIER_USER_UNLINKED",
                "Supplier",
                supplierId,
                null);

        return saved;
    }

    public void deleteSupplier(UUID id) {

        if (!supplierRepository.existsById(id)) {
            throw new ResourceNotFoundException(
                    "Supplier not found");
        }

        supplierRepository.deleteById(id);
    }
}