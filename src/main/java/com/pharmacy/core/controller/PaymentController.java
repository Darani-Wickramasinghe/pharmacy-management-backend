package com.pharmacy.core.controller;

import com.pharmacy.core.entity.Payment;
import com.pharmacy.core.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(
            PaymentService paymentService) {

        this.paymentService = paymentService;
    }

    @GetMapping
    public List<Payment> getAllPayments() {

        return paymentService.getAllPayments();
    }

    @GetMapping("/{id}")
    public Payment getPaymentById(
            @PathVariable UUID id) {

        return paymentService.getPaymentById(id);
    }

    @GetMapping("/sale/{saleId}")
    public List<Payment> getPaymentsBySale(
            @PathVariable UUID saleId) {

        return paymentService
                .getPaymentsBySale(saleId);
    }

    @GetMapping("/method/{paymentMethod}")
    public List<Payment> getPaymentsByMethod(
            @PathVariable String paymentMethod) {

        return paymentService
                .getPaymentsByMethod(paymentMethod);
    }

    @GetMapping("/status/{paymentStatus}")
    public List<Payment> getPaymentsByStatus(
            @PathVariable String paymentStatus) {

        return paymentService
                .getPaymentsByStatus(paymentStatus);
    }

    @PostMapping("/sale/{saleId}")
    @ResponseStatus(HttpStatus.CREATED)
    public Payment createPayment(
            @PathVariable UUID saleId,
            @RequestBody @Valid Payment payment) {

        return paymentService.createPayment(
                saleId,
                payment
        );
    }

    @PutMapping("/{id}")
    public Payment updatePayment(
            @PathVariable UUID id,
            @RequestBody @Valid Payment payment) {

        return paymentService.updatePayment(
                id,
                payment
        );
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePayment(
            @PathVariable UUID id) {

        paymentService.deletePayment(id);
    }
}