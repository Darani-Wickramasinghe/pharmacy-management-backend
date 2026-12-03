package com.pharmacy.core.service;

import com.pharmacy.core.entity.Grn;
import com.pharmacy.core.entity.PurchaseOrder;
import com.pharmacy.core.entity.Supplier;
import com.pharmacy.core.entity.User;
import com.pharmacy.core.exception.ResourceNotFoundException;
import com.pharmacy.core.repository.GrnItemRepository;
import com.pharmacy.core.repository.GrnRepository;
import com.pharmacy.core.repository.PurchaseOrderRepository;
import com.pharmacy.core.repository.SupplierRepository;
import com.pharmacy.core.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class GrnService {

    private static final Set<String> RECEIVABLE_ORDER_STATUSES =
            Set.of(PurchaseOrderService.ACCEPTED,
                    PurchaseOrderService.PARTIALLY_RECEIVED);

    private final GrnRepository grnRepository;
    private final GrnItemRepository grnItemRepository;
    private final SupplierRepository supplierRepository;
    private final UserRepository userRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;

    public GrnService(
            GrnRepository grnRepository,
            GrnItemRepository grnItemRepository,
            SupplierRepository supplierRepository,
            UserRepository userRepository,
            PurchaseOrderRepository purchaseOrderRepository) {

        this.grnRepository = grnRepository;
        this.grnItemRepository = grnItemRepository;
        this.supplierRepository = supplierRepository;
        this.userRepository = userRepository;
        this.purchaseOrderRepository = purchaseOrderRepository;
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

    @Transactional
    public Grn createGrn(
            UUID supplierId,
            UUID receivedById,
            UUID purchaseOrderId,
            Grn grn) {

        Supplier supplier =
                supplierRepository.findById(supplierId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Supplier not found"));

        User user =
                userRepository.findById(receivedById)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "User not found"));

        if (grnRepository.findByGrnNumber(grn.getGrnNumber())
                .isPresent()) {

            throw new IllegalArgumentException(
                    "GRN number already exists");
        }

        PurchaseOrder purchaseOrder = null;

        if (purchaseOrderId != null) {

            purchaseOrder =
                    purchaseOrderRepository.findById(purchaseOrderId)
                            .orElseThrow(() ->
                                    new ResourceNotFoundException(
                                            "Purchase order not found"));

            if (!purchaseOrder.getSupplier().getSupplierId()
                    .equals(supplierId)) {

                throw new IllegalArgumentException(
                        "The purchase order belongs to a different "
                                + "supplier");
            }

            if (!RECEIVABLE_ORDER_STATUSES.contains(
                    purchaseOrder.getStatus())) {

                throw new IllegalArgumentException(
                        "Goods can only be received against an accepted "
                                + "purchase order (current status: "
                                + purchaseOrder.getStatus() + ")");
            }
        }

        grn.setGrnId(null);
        grn.setSupplier(supplier);
        grn.setReceivedBy(user);
        grn.setPurchaseOrder(purchaseOrder);

        if (grn.getReceivedDate() == null) {
            grn.setReceivedDate(LocalDateTime.now());
        }

        if (grn.getCreatedAt() == null) {
            grn.setCreatedAt(LocalDateTime.now());
        }

        if (grn.getStatus() == null || grn.getStatus().isBlank()) {
            grn.setStatus("RECEIVED");
        }

        grn.setTotalAmount(BigDecimal.ZERO);

        return grnRepository.save(grn);
    }

    public Grn updateGrn(UUID id, Grn updatedGrn) {

        Grn existingGrn =
                grnRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "GRN not found"));

        existingGrn.setSupplierInvoiceNo(
                updatedGrn.getSupplierInvoiceNo());

        existingGrn.setReceivedDate(
                updatedGrn.getReceivedDate());

        existingGrn.setStatus(
                updatedGrn.getStatus());


        return grnRepository.save(existingGrn);
    }

    public void deleteGrn(UUID id) {

        if (!grnRepository.existsById(id)) {
            throw new ResourceNotFoundException(
                    "GRN not found");
        }

        if (!grnItemRepository.findByGrnGrnId(id).isEmpty()) {
            throw new IllegalArgumentException(
                    "Remove the GRN items first so the received "
                            + "stock is reversed correctly");
        }

        grnRepository.deleteById(id);
    }
}
