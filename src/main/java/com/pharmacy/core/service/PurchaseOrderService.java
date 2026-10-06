package com.pharmacy.core.service;

import com.pharmacy.core.exception.ResourceNotFoundException;
import com.pharmacy.core.entity.PurchaseOrder;
import com.pharmacy.core.entity.Supplier;
import com.pharmacy.core.entity.User;
import com.pharmacy.core.repository.PurchaseOrderRepository;
import com.pharmacy.core.repository.SupplierRepository;
import com.pharmacy.core.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class PurchaseOrderService {

    private final PurchaseOrderRepository purchaseOrderRepository;
    private final SupplierRepository supplierRepository;
    private final UserRepository userRepository;

    public PurchaseOrderService(
            PurchaseOrderRepository purchaseOrderRepository,
            SupplierRepository supplierRepository,
            UserRepository userRepository) {

        this.purchaseOrderRepository = purchaseOrderRepository;
        this.supplierRepository = supplierRepository;
        this.userRepository = userRepository;
    }

    public List<PurchaseOrder> getAllPurchaseOrders() {
        return purchaseOrderRepository.findAll();
    }

    public PurchaseOrder getPurchaseOrderById(UUID id) {

        return purchaseOrderRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Purchase order not found"));
    }

    public PurchaseOrder createPurchaseOrder(
            UUID supplierId,
            UUID createdById,
            PurchaseOrder purchaseOrder) {

        if (purchaseOrderRepository.existsByOrderNumber(
                purchaseOrder.getOrderNumber())) {

            throw new RuntimeException(
                    "Order number already exists");
        }

        Supplier supplier =
                supplierRepository.findById(supplierId)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Supplier not found"));

        User user =
                userRepository.findById(createdById)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "User not found"));

        purchaseOrder.setSupplier(supplier);
        purchaseOrder.setCreatedBy(user);

        return purchaseOrderRepository.save(
                purchaseOrder);
    }

    public PurchaseOrder updatePurchaseOrder(
            UUID id,
            PurchaseOrder updatedOrder) {

        PurchaseOrder existingOrder =
                purchaseOrderRepository.findById(id)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Purchase order not found"));

        existingOrder.setExpectedDate(
                updatedOrder.getExpectedDate());

        existingOrder.setStatus(
                updatedOrder.getStatus());

        existingOrder.setTotalAmount(
                updatedOrder.getTotalAmount());

        return purchaseOrderRepository.save(
                existingOrder);
    }

    public PurchaseOrder acceptPurchaseOrder(UUID id) {

        PurchaseOrder purchaseOrder =
                purchaseOrderRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Purchase order not found"));

        if ("ACCEPTED".equalsIgnoreCase(purchaseOrder.getStatus())) {
            throw new RuntimeException(
                    "Purchase order is already accepted");
        }

        if ("REJECTED".equalsIgnoreCase(purchaseOrder.getStatus())) {
            throw new RuntimeException(
                    "Rejected purchase order cannot be accepted");
        }

        purchaseOrder.setStatus("ACCEPTED");

        return purchaseOrderRepository.save(purchaseOrder);
    }

    public PurchaseOrder rejectPurchaseOrder(UUID id) {

        PurchaseOrder purchaseOrder =
                purchaseOrderRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Purchase order not found"));

        if ("REJECTED".equalsIgnoreCase(purchaseOrder.getStatus())) {
            throw new RuntimeException(
                    "Purchase order is already rejected");
        }

        if ("ACCEPTED".equalsIgnoreCase(purchaseOrder.getStatus())) {
            throw new RuntimeException(
                    "Accepted purchase order cannot be rejected");
        }

        purchaseOrder.setStatus("REJECTED");

        return purchaseOrderRepository.save(purchaseOrder);
    }

    public void deletePurchaseOrder(UUID id) {

        if (!purchaseOrderRepository.existsById(id)) {
            throw new RuntimeException(
                    "Purchase order not found");
        }

        purchaseOrderRepository.deleteById(id);
    }
}