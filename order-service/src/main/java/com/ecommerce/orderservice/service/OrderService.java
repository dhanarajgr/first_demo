package com.ecommerce.orderservice.service;

import com.ecommerce.orderservice.client.NotificationServiceClient;
import com.ecommerce.orderservice.client.PaymentServiceClient;
import com.ecommerce.orderservice.client.ProductServiceClient;
import com.ecommerce.orderservice.client.UserServiceClient;
import com.ecommerce.orderservice.dto.OrderRequest;
import com.ecommerce.orderservice.dto.OrderResponse;
import com.ecommerce.orderservice.dto.ProductDTO;
import com.ecommerce.orderservice.dto.UserDTO;
import com.ecommerce.orderservice.entity.Order;
import com.ecommerce.orderservice.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductServiceClient productServiceClient;
    private final PaymentServiceClient paymentServiceClient;
    private final NotificationServiceClient notificationServiceClient;
    private final UserServiceClient userServiceClient;


    @Transactional
    public OrderResponse createOrder(OrderRequest request) {
        log.info("Creating order for user: {}, product: {}", request.getUserId(), request.getProductId());

        //  VALIDATE USER EXISTS IN USER SERVICE
        try {
            UserDTO user = userServiceClient.getUserById(request.getUserId());
            log.info("User validated: {} (ID: {})", user.getEmail(), user.getId());

            // Check if user account is active
            if (!"ACTIVE".equals(user.getAccountStatus())) {
                throw new RuntimeException("User account is not active. Status: " + user.getAccountStatus());
            }
        } catch (Exception e) {
            log.error("User validation failed for userId: {}", request.getUserId(), e);
            throw new RuntimeException("User not found or validation failed for ID: " + request.getUserId());
        }

        // 1. Get product details from Product Service
        ProductDTO product = productServiceClient.getProductById(request.getProductId());
        log.info("Product found: {}", product.getName());

        // 2. Check if enough stock
        if (product.getStockQuantity() < request.getQuantity()) {
            throw new RuntimeException("Insufficient stock! Available: " + product.getStockQuantity()
                    + ", Requested: " + request.getQuantity());
        }

        // 3. Calculate total amount
        Double totalAmount = product.getPrice() * request.getQuantity();

        // 4. Create order
        Order order = new Order();
        order.setUserId(request.getUserId());
        order.setProductId(request.getProductId());
        order.setQuantity(request.getQuantity());
        order.setTotalAmount(totalAmount);
        order.setOrderStatus("CREATED");
        order.setPaymentStatus("PENDING");

        Order savedOrder = orderRepository.save(order);
        log.info("Order created with ID: {}", savedOrder.getId());

        // 5. Process payment
        Map<String, Object> paymentRequest = new HashMap<>();
        paymentRequest.put("orderId", savedOrder.getId());
        paymentRequest.put("userId", savedOrder.getUserId());
        paymentRequest.put("amount", savedOrder.getTotalAmount());
        paymentRequest.put("paymentMethod", "CREDIT_CARD");

        Map<String, Object> paymentResponse = paymentServiceClient.processPayment(paymentRequest);
        String paymentStatus = (String) paymentResponse.get("paymentStatus");
        log.info("Payment status: {}", paymentStatus);

        // 6. Update order based on payment result
        if ("SUCCESS".equals(paymentStatus)) {
            savedOrder.setOrderStatus("CONFIRMED");
            savedOrder.setPaymentStatus("PAID");

            // 7. Reduce stock only if payment is successful
            productServiceClient.reduceStock(request.getProductId(), request.getQuantity());
            log.info("Stock reduced for product: {}", request.getProductId());
        } else {
            savedOrder.setOrderStatus("FAILED");
            savedOrder.setPaymentStatus("FAILED");
            log.warn("Order failed due to payment failure: {}", savedOrder.getId());
        }

        Order updatedOrder = orderRepository.save(savedOrder);
        log.info("Order updated with ID: {} and status: {}", updatedOrder.getId(), updatedOrder.getOrderStatus());

        // 8. Send notification if order is confirmed
        if ("CONFIRMED".equals(savedOrder.getOrderStatus())) {
            sendOrderConfirmationNotification(savedOrder);
        }

        return convertToResponse(updatedOrder);
    }
    public List<OrderResponse> getAllOrders() {
        log.info("Fetching all orders");
        return orderRepository.findAll()
                .stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    public OrderResponse getOrderById(Long id) {
        log.info("Fetching order with ID: {}", id);
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Order not found with ID: " + id));
        return convertToResponse(order);
    }

    public List<OrderResponse> getOrdersByUser(Long userId) {
        log.info("Fetching orders for user: {}", userId);
        return orderRepository.findByUserId(userId)
                .stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public OrderResponse updateOrderStatus(Long id, String status) {
        log.info("Updating order status for ID: {} to {}", id, status);

        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Order not found with ID: " + id));

        order.setOrderStatus(status);
        Order updatedOrder = orderRepository.save(order);
        log.info("Order status updated for ID: {}", id);

        return convertToResponse(updatedOrder);
    }

    @Transactional
    public void cancelOrder(Long id) {
        log.info("Cancelling order with ID: {}", id);

        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Order not found with ID: " + id));

        // Only allow cancellation if order is CREATED or CONFIRMED
        if (!order.getOrderStatus().equals("CREATED") && !order.getOrderStatus().equals("CONFIRMED")) {
            throw new RuntimeException("Cannot cancel order with status: " + order.getOrderStatus());
        }

        order.setOrderStatus("CANCELLED");
        orderRepository.save(order);
        log.info("Order cancelled with ID: {}", id);
    }

    private void sendOrderConfirmationNotification(Order order) {
        try {
            Map<String, Object> notificationRequest = new HashMap<>();
            notificationRequest.put("userId", order.getUserId());
            notificationRequest.put("orderId", order.getId());
            notificationRequest.put("message", String.format(
                    "Your order #%d has been confirmed! Total amount: $%.2f",
                    order.getId(),
                    order.getTotalAmount()
            ));
            notificationRequest.put("type", "ORDER_CONFIRMATION");
            notificationRequest.put("channel", "EMAIL");

            notificationServiceClient.sendNotification(notificationRequest);
            log.info("Notification sent for order: {}", order.getId());
        } catch (Exception e) {
            log.error("Failed to send notification for order: {}", order.getId(), e);
            // Don't fail the order if notification fails
        }
    }

    private OrderResponse convertToResponse(Order order) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        return new OrderResponse(
                order.getId(),
                order.getUserId(),
                order.getProductId(),
                order.getQuantity(),
                order.getTotalAmount(),
                order.getOrderStatus(),
                order.getPaymentStatus(),
                order.getCreatedAt() != null ? order.getCreatedAt().format(formatter) : null
        );
    }
}