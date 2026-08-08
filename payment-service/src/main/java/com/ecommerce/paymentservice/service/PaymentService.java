package com.ecommerce.paymentservice.service;

import com.ecommerce.paymentservice.dto.PaymentRequest;
import com.ecommerce.paymentservice.dto.PaymentResponse;
import com.ecommerce.paymentservice.entity.Payment;
import com.ecommerce.paymentservice.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final PaymentRepository paymentRepository;

    @Transactional
    public PaymentResponse processPayment(PaymentRequest request) {
        log.info("Processing payment for order: {}, user: {}, amount: {}",
                request.getOrderId(), request.getUserId(), request.getAmount());

        // Simulate payment processing
        // In real scenario, this would call external payment gateway
        boolean paymentSuccess = simulatePaymentProcessing();

        Payment payment = new Payment();
        payment.setOrderId(request.getOrderId());
        payment.setUserId(request.getUserId());
        payment.setAmount(request.getAmount());
        payment.setPaymentMethod(request.getPaymentMethod() != null ? request.getPaymentMethod() : "CREDIT_CARD");

        if (paymentSuccess) {
            payment.setPaymentStatus("SUCCESS");
            payment.setTransactionId(generateTransactionId());
            payment.setPaymentDate(LocalDateTime.now());
            log.info("Payment successful for order: {}", request.getOrderId());
        } else {
            payment.setPaymentStatus("FAILED");
            log.warn("Payment failed for order: {}", request.getOrderId());
        }

        Payment savedPayment = paymentRepository.save(payment);
        log.info("Payment recorded with ID: {}", savedPayment.getId());

        return convertToResponse(savedPayment);
    }

    public PaymentResponse getPaymentById(Long id) {
        log.info("Fetching payment by ID: {}", id);
        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Payment not found with ID: " + id));
        return convertToResponse(payment);
    }

    public PaymentResponse getPaymentByOrderId(Long orderId) {
        log.info("Fetching payment by order ID: {}", orderId);
        Payment payment = paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new RuntimeException("Payment not found for order ID: " + orderId));
        return convertToResponse(payment);
    }

    public List<PaymentResponse> getPaymentsByUser(Long userId) {
        log.info("Fetching payments for user: {}", userId);
        return paymentRepository.findByUserId(userId)
                .stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    public List<PaymentResponse> getAllPayments() {
        log.info("Fetching all payments");
        return paymentRepository.findAll()
                .stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public PaymentResponse updatePaymentStatus(Long id, String status) {
        log.info("Updating payment status for ID: {} to {}", id, status);

        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Payment not found with ID: " + id));

        payment.setPaymentStatus(status);
        if (status.equals("SUCCESS") && payment.getTransactionId() == null) {
            payment.setTransactionId(generateTransactionId());
            payment.setPaymentDate(LocalDateTime.now());
        }

        Payment updatedPayment = paymentRepository.save(payment);
        log.info("Payment status updated for ID: {}", id);

        return convertToResponse(updatedPayment);
    }

    // Simulate payment processing (70% success rate for learning purposes)
    private boolean simulatePaymentProcessing() {
        // Random success/failure for learning
        // In real app, this would call a payment gateway
        return Math.random() < 0.7; // 70% success rate
    }

    private String generateTransactionId() {
        return "TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private PaymentResponse convertToResponse(Payment payment) {
        return new PaymentResponse(
                payment.getId(),
                payment.getOrderId(),
                payment.getUserId(),
                payment.getAmount(),
                payment.getPaymentMethod(),
                payment.getPaymentStatus(),
                payment.getTransactionId(),
                payment.getPaymentDate(),
                payment.getCreatedAt()
        );
    }
}