package com.pharmacy.core.service;

import com.pharmacy.core.exception.ResourceNotFoundException;
import com.pharmacy.core.entity.Payment;
import com.pharmacy.core.entity.Sale;
import com.pharmacy.core.repository.PaymentRepository;
import com.pharmacy.core.repository.SaleRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final SaleRepository saleRepository;

    public PaymentService(
            PaymentRepository paymentRepository,
            SaleRepository saleRepository) {

        this.paymentRepository = paymentRepository;
        this.saleRepository = saleRepository;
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

    public Payment createPayment(
            UUID saleId,
            Payment payment) {

        Sale sale =
                saleRepository.findById(saleId)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Sale not found"));

        if (payment.getAmount() == null ||
                payment.getAmount()
                        .compareTo(BigDecimal.ZERO) <= 0) {

            throw new RuntimeException(
                    "Payment amount must be greater than zero");
        }

        if (payment.getPaymentMethod() == null ||
                payment.getPaymentMethod().isBlank()) {

            throw new RuntimeException(
                    "Payment method is required");
        }

        if (payment.getPaymentStatus() == null ||
                payment.getPaymentStatus().isBlank()) {

            payment.setPaymentStatus("COMPLETED");
        }

        if (payment.getTransactionReference() != null &&
                !payment.getTransactionReference().isBlank() &&
                paymentRepository.existsByTransactionReference(
                        payment.getTransactionReference())) {

            throw new RuntimeException(
                    "Transaction reference already exists");
        }

        if (payment.getPaymentDate() == null) {
            payment.setPaymentDate(LocalDateTime.now());
        }

        payment.setSale(sale);

        return paymentRepository.save(payment);
    }

    public Payment updatePayment(
            UUID id,
            Payment updatedPayment) {

        Payment existingPayment =
                paymentRepository.findById(id)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Payment not found"));

        if (updatedPayment.getAmount() == null ||
                updatedPayment.getAmount()
                        .compareTo(BigDecimal.ZERO) <= 0) {

            throw new RuntimeException(
                    "Payment amount must be greater than zero");
        }

        if (updatedPayment.getPaymentMethod() == null ||
                updatedPayment.getPaymentMethod().isBlank()) {

            throw new RuntimeException(
                    "Payment method is required");
        }

        existingPayment.setAmount(
                updatedPayment.getAmount());

        existingPayment.setPaymentMethod(
                updatedPayment.getPaymentMethod());

        if (updatedPayment.getPaymentStatus() != null &&
                !updatedPayment.getPaymentStatus().isBlank()) {

            existingPayment.setPaymentStatus(
                    updatedPayment.getPaymentStatus());
        }

        existingPayment.setTransactionReference(
                updatedPayment.getTransactionReference());

        return paymentRepository.save(existingPayment);
    }

    public void deletePayment(UUID id) {

        if (!paymentRepository.existsById(id)) {

            throw new RuntimeException(
                    "Payment not found");
        }

        paymentRepository.deleteById(id);
    }
}