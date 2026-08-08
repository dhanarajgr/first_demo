package com.ecommerce.apigateway.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/fallback")
public class FallbackController {

    @RequestMapping("/user-service")
    public ResponseEntity<Map<String, Object>> userServiceFallback() {
        return getFallbackResponse("User Service");
    }

    @RequestMapping("/product-service")
    public ResponseEntity<Map<String, Object>> productServiceFallback() {
        return getFallbackResponse("Product Service");
    }

    @RequestMapping("/order-service")
    public ResponseEntity<Map<String, Object>> orderServiceFallback() {
        return getFallbackResponse("Order Service");
    }

    @RequestMapping("/payment-service")
    public ResponseEntity<Map<String, Object>> paymentServiceFallback() {
        return getFallbackResponse("Payment Service");
    }

    @RequestMapping("/notification-service")
    public ResponseEntity<Map<String, Object>> notificationServiceFallback() {
        return getFallbackResponse("Notification Service");
    }

    private ResponseEntity<Map<String, Object>> getFallbackResponse(String serviceName) {
        Map<String, Object> response = new HashMap<>();
        response.put("timestamp", java.time.LocalDateTime.now());
        response.put("message", serviceName + " is currently unavailable. Please try again later.");
        response.put("status", HttpStatus.SERVICE_UNAVAILABLE.value());
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(response);
    }
}