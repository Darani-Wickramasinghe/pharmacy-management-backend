package com.pharmacy.core.repository;

import com.pharmacy.core.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PaymentRepository
        extends JpaRepository<Payment, UUID> {

    List<Payment> findBySaleSaleId(UUID saleId);

    List<Payment> findByPaymentMethod(String paymentMethod);

    List<Payment> findByPaymentStatus(String paymentStatus);

    boolean existsByTransactionReference(
            String transactionReference
    );
}