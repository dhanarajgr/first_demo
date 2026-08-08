package com.ecommerce.orderservice.controller;

import com.ecommerce.orderservice.dto.OrderRequest;
import com.ecommerce.orderservice.dto.OrderResponse;
import com.ecommerce.orderservice.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
@Slf4j
public class OrderController {

    private final OrderService orderService;

    // ✅ Any authenticated user can create an order
    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<OrderResponse> createOrder(
            @RequestBody OrderRequest request,
            @RequestHeader(value = "X-User-Id", required = false) Long userIdFromGateway) {

        log.info("REST request to create order");

        // Get userId from Gateway (extracted from JWT)
        if (userIdFromGateway == null) {
            throw new RuntimeException("User ID not found in request headers. Please authenticate.");
        }

        // Set userId from trusted source
        request.setUserId(userIdFromGateway);

        OrderResponse order = orderService.createOrder(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(order);
    }

    // ADMIN only - Get all orders
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<OrderResponse>> getAllOrders() {
        log.info("REST request to get all orders");
        List<OrderResponse> orders = orderService.getAllOrders();
        return ResponseEntity.ok(orders);
    }
    //  User can view their own orders
    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<OrderResponse>> getMyOrders(
            @RequestHeader(value = "X-User-Id", required = false) Long userIdFromGateway) {

        log.info("REST request to get my orders");

        if (userIdFromGateway == null) {
            throw new RuntimeException("User not authenticated");
        }

        // Get orders for the authenticated user
        List<OrderResponse> orders = orderService.getOrdersByUser(userIdFromGateway);
        return ResponseEntity.ok(orders);
    }

    //  User can view their own order, ADMIN can view any
    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<OrderResponse> getOrderById(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) Long userIdFromGateway) {

        log.info("REST request to get order by ID: {}", id);

        // Get the order
        OrderResponse order = orderService.getOrderById(id);

        // Check if user is authorized to view this order
        if (userIdFromGateway == null) {
            throw new RuntimeException("User not authenticated");
        }

        // Allow if user owns the order OR is ADMIN
        if (!order.getUserId().equals(userIdFromGateway) &&
                !SecurityContextHolder.getContext().getAuthentication()
                        .getAuthorities().stream()
                        .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))) {
            throw new RuntimeException("Access denied. You can only view your own orders.");
        }

        return ResponseEntity.ok(order);
    }

    //  User can view their own orders, ADMIN can view any user's orders
    @GetMapping("/user/{userId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<OrderResponse>> getOrdersByUser(
            @PathVariable Long userId,
            @RequestHeader(value = "X-User-Id", required = false) Long userIdFromGateway) {

        log.info("REST request to get orders for user: {}", userId);

        // Check if user is authorized to view these orders
        if (userIdFromGateway == null) {
            throw new RuntimeException("User not authenticated");
        }

        // Allow if user is requesting their own orders OR is ADMIN
        if (!userId.equals(userIdFromGateway) &&
                !SecurityContextHolder.getContext().getAuthentication()
                        .getAuthorities().stream()
                        .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))) {
            throw new RuntimeException("Access denied. You can only view your own orders.");
        }

        List<OrderResponse> orders = orderService.getOrdersByUser(userId);
        return ResponseEntity.ok(orders);
    }

    //  ADMIN only - Update order status
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<OrderResponse> updateOrderStatus(
            @PathVariable Long id,
            @RequestParam String status) {
        log.info("REST request to update order status: {} to {}", id, status);
        OrderResponse order = orderService.updateOrderStatus(id, status);
        return ResponseEntity.ok(order);
    }

    //  User can cancel their own order, ADMIN can cancel any
    @DeleteMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> cancelOrder(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) Long userIdFromGateway) {

        log.info("REST request to cancel order: {}", id);

        // Get the order
        OrderResponse order = orderService.getOrderById(id);

        // Check if user is authorized to cancel this order
        if (userIdFromGateway == null) {
            throw new RuntimeException("User not authenticated");
        }

        // Allow if user owns the order OR is ADMIN
        if (!order.getUserId().equals(userIdFromGateway) &&
                !SecurityContextHolder.getContext().getAuthentication()
                        .getAuthorities().stream()
                        .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))) {
            throw new RuntimeException("Access denied. You can only cancel your own orders.");
        }

        orderService.cancelOrder(id);
        return ResponseEntity.noContent().build();
    }
}