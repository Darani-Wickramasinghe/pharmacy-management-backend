package com.pharmacy.core.service;

import com.pharmacy.core.exception.ResourceNotFoundException;
import com.pharmacy.core.entity.Payment;
import com.pharmacy.core.entity.Sale;
import com.pharmacy.core.repository.PaymentRepository;
import com.pharmacy.core.repository.SaleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.pharmacy.core.repository.SaleItemRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final SaleRepository saleRepository;
    private final SaleItemRepository saleItemRepository;
    private final SaleService saleService;

    public PaymentService(
            PaymentRepository paymentRepository,
            SaleRepository saleRepository,
            SaleItemRepository saleItemRepository,
            SaleService saleService) {

        this.paymentRepository = paymentRepository;
        this.saleRepository = saleRepository;
        this.saleItemRepository = saleItemRepository;
        this.saleService = saleService;
    }

    public List<Payment> getAllPayments() {
        return paymentRepository.findAll();
    }

    public Payment getPaymentById(UUID id) {

        return paymentRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Payment not found"));
    }

    public List<Payment> getPaymentsBySale(
            UUID saleId) {

        return paymentRepository
                .findBySaleSaleId(saleId);
    }

    public List<Payment> getPaymentsByMethod(
            String paymentMethod) {

        return paymentRepository
                .findByPaymentMethod(paymentMethod);
    }

    public List<Payment> getPaymentsByStatus(
            String paymentStatus) {

        return paymentRepository
                .findByPaymentStatus(paymentStatus);
    }

    @Transactional
    public Payment createPayment(UUID saleId, Payment payment) {

        Sale sale = saleRepository.findById(saleId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Sale not found"));

        if ("COMPLETED".equalsIgnoreCase(sale.getStatus())) {
            throw new IllegalArgumentException(
                    "This sale has already been paid"
            );
        }

        // A sale must contain at least one medicine.
        if (saleItemRepository.findBySaleSaleId(saleId).isEmpty()) {
            throw new IllegalArgumentException(
                    "Cannot accept payment for an empty sale"
            );
        }

// Recalculate the amount using the actual sale items.
        sale = saleService.calculateSaleTotal(saleId);

        if (payment.getAmount() == null ||
                payment.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Payment amount must be greater than zero"
            );
        }

        if (payment.getPaymentMethod() == null ||
                payment.getPaymentMethod().isBlank()) {
            throw new IllegalArgumentException(
                    "Payment method is required"
            );
        }

        if (payment.getAmount().compareTo(sale.getTotalAmount()) != 0) {
            throw new IllegalArgumentException(
                    "Full payment is required. Payment amount must equal sale total"
            );
        }

        if (payment.getPaymentStatus() != null &&
                !payment.getPaymentStatus().isBlank() &&
                !"COMPLETED".equalsIgnoreCase(payment.getPaymentStatus().trim())) {
            throw new IllegalArgumentException(
                    "Only completed payments are accepted"
            );
        }

        if (payment.getTransactionReference() != null &&
                !payment.getTransactionReference().isBlank() &&
                paymentRepository.existsByTransactionReference(
                        payment.getTransactionReference())) {
            throw new IllegalArgumentException(
                    "Transaction reference already exists"
            );
        }

        payment.setPaymentStatus("COMPLETED");

        if (payment.getPaymentDate() == null) {
            payment.setPaymentDate(LocalDateTime.now());
        }

        payment.setSale(sale);

        Payment savedPayment = paymentRepository.save(payment);

        sale.setStatus("COMPLETED");
        saleRepository.save(sale);

        return savedPayment;
    }

    @Transactional
    public Payment updatePayment(UUID id, Payment updatedPayment) {

        Payment existingPayment = paymentRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Payment not found"));

        throw new IllegalArgumentException(
                "Payment records cannot be updated. Create a new sale and payment if a correction is required."
        );
    }

    @Transactional
    public void deletePayment(UUID id) {

        paymentRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Payment not found"));

        throw new IllegalArgumentException(
                "Payment records cannot be deleted"
        );
    }
}