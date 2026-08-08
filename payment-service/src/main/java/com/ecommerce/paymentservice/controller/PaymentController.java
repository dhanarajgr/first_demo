package com.ecommerce.paymentservice.controller;

import com.ecommerce.paymentservice.dto.PaymentRequest;
import com.ecommerce.paymentservice.dto.PaymentResponse;
import com.ecommerce.paymentservice.dto.PaymentStatusRequest;
import com.ecommerce.paymentservice.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
@Slf4j
public class PaymentController {

    private final PaymentService paymentService;

    // ✅ Any authenticated user can process payment (called by Order Service)
    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<PaymentResponse> processPayment(@Valid @RequestBody PaymentRequest request) {
        log.info("REST request to process payment for order: {}", request.getOrderId());
        PaymentResponse response = paymentService.processPayment(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // ✅ User can view their own payment, ADMIN can view any
    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<PaymentResponse> getPaymentById(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) Long userIdFromGateway) {

        log.info("REST request to get payment by ID: {}", id);

        if (userIdFromGateway == null) {
            throw new RuntimeException("User not authenticated");
        }

        PaymentResponse payment = paymentService.getPaymentById(id);

        // Check if user is authorized
        boolean isAdmin = SecurityContextHolder.getContext().getAuthentication()
                .getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        if (!payment.getUserId().equals(userIdFromGateway) && !isAdmin) {
            throw new RuntimeException("Access denied. You can only view your own payments.");
        }

        return ResponseEntity.ok(payment);
    }

    // ✅ User can view their own payment by order, ADMIN can view any
    @GetMapping("/order/{orderId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<PaymentResponse> getPaymentByOrderId(
            @PathVariable Long orderId,
            @RequestHeader(value = "X-User-Id", required = false) Long userIdFromGateway) {

        log.info("REST request to get payment by order ID: {}", orderId);

        if (userIdFromGateway == null) {
            throw new RuntimeException("User not authenticated");
        }

        PaymentResponse payment = paymentService.getPaymentByOrderId(orderId);

        // Check if user is authorized
        boolean isAdmin = SecurityContextHolder.getContext().getAuthentication()
                .getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        if (!payment.getUserId().equals(userIdFromGateway) && !isAdmin) {
            throw new RuntimeException("Access denied. You can only view your own payments.");
        }

        return ResponseEntity.ok(payment);
    }

    // ✅ User can view their own payments
    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<PaymentResponse>> getMyPayments(
            @RequestHeader(value = "X-User-Id", required = false) Long userIdFromGateway) {

        log.info("REST request to get my payments");

        if (userIdFromGateway == null) {
            throw new RuntimeException("User not authenticated");
        }

        List<PaymentResponse> payments = paymentService.getPaymentsByUser(userIdFromGateway);
        return ResponseEntity.ok(payments);
    }

    // ✅ ADMIN only - Get payments by user
    @GetMapping("/user/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<PaymentResponse>> getPaymentsByUser(@PathVariable Long userId) {
        log.info("REST request to get payments for user: {}", userId);
        List<PaymentResponse> payments = paymentService.getPaymentsByUser(userId);
        return ResponseEntity.ok(payments);
    }

    // ✅ ADMIN only - Get all payments
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<PaymentResponse>> getAllPayments() {
        log.info("REST request to get all payments");
        List<PaymentResponse> payments = paymentService.getAllPayments();
        return ResponseEntity.ok(payments);
    }

    // ✅ ADMIN only - Update payment status
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PaymentResponse> updatePaymentStatus(
            @PathVariable Long id,
            @RequestBody PaymentStatusRequest request) {
        log.info("REST request to update payment status: {} to {}", id, request.getPaymentStatus());
        PaymentResponse response = paymentService.updatePaymentStatus(id, request.getPaymentStatus());
        return ResponseEntity.ok(response);
    }
}