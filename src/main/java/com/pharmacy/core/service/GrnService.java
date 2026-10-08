package com.pharmacy.core.service;

import com.pharmacy.core.exception.ResourceNotFoundException;
import com.pharmacy.core.entity.Grn;
import com.pharmacy.core.entity.Supplier;
import com.pharmacy.core.entity.User;
import com.pharmacy.core.repository.GrnRepository;
import com.pharmacy.core.repository.SupplierRepository;
import com.pharmacy.core.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class GrnService {

    private final GrnRepository grnRepository;
    private final SupplierRepository supplierRepository;
    private final UserRepository userRepository;

    public GrnService(
            GrnRepository grnRepository,
            SupplierRepository supplierRepository,
            UserRepository userRepository) {

        this.grnRepository = grnRepository;
        this.supplierRepository = supplierRepository;
        this.userRepository = userRepository;
    }

    public List<Grn> getAllGrns() {
        return grnRepository.findAll();
    }

    public Grn getGrnById(UUID id) {

        return grnRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "GRN not found"));
    }

    public Grn createGrn(
            UUID supplierId,
            UUID receivedById,
            Grn grn) {

        Supplier supplier =
                supplierRepository.findById(supplierId)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Supplier not found"));

        User user =
                userRepository.findById(receivedById)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "User not found"));

        grn.setSupplier(supplier);
        grn.setReceivedBy(user);

        if (grn.getReceivedDate() == null) {
            grn.setReceivedDate(LocalDateTime.now());
        }

        if (grn.getCreatedAt() == null) {
            grn.setCreatedAt(LocalDateTime.now());
        }

        if (grn.getStatus() == null) {
            grn.setStatus("RECEIVED");
        }

        if (grn.getTotalAmount() == null) {
            grn.setTotalAmount(BigDecimal.ZERO);
        }

        return grnRepository.save(grn);
    }

    public Grn updateGrn(UUID id, Grn updatedGrn) {

        Grn existingGrn =
                grnRepository.findById(id)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "GRN not found"));

        existingGrn.setSupplierInvoiceNo(
                updatedGrn.getSupplierInvoiceNo());

        existingGrn.setReceivedDate(
                updatedGrn.getReceivedDate());

        existingGrn.setTotalAmount(
                updatedGrn.getTotalAmount());

        existingGrn.setStatus(
                updatedGrn.getStatus());

        return grnRepository.save(existingGrn);
    }

    public void deleteGrn(UUID id) {

        if (!grnRepository.existsById(id)) {
            throw new RuntimeException(
                    "GRN not found");
        }

        grnRepository.deleteById(id);
    }
}