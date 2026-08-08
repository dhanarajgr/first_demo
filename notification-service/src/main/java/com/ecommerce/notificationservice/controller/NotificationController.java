package com.ecommerce.notificationservice.controller;

import com.ecommerce.notificationservice.dto.NotificationRequest;
import com.ecommerce.notificationservice.dto.NotificationResponse;
import com.ecommerce.notificationservice.service.NotificationService;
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
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@Slf4j
public class NotificationController {

    private final NotificationService notificationService;

    // Any authenticated user can send notification (called by Order Service)
    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<NotificationResponse> sendNotification(@Valid @RequestBody NotificationRequest request) {
        log.info("REST request to send notification to user: {}", request.getUserId());
        NotificationResponse response = notificationService.sendNotification(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    //  User can view their own notification, ADMIN can view any
    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<NotificationResponse> getNotificationById(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) Long userIdFromGateway) {

        log.info("REST request to get notification by ID: {}", id);

        if (userIdFromGateway == null) {
            throw new RuntimeException("User not authenticated");
        }

        NotificationResponse notification = notificationService.getNotificationById(id);

        // Check if user is authorized
        boolean isAdmin = SecurityContextHolder.getContext().getAuthentication()
                .getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        if (!notification.getUserId().equals(userIdFromGateway) && !isAdmin) {
            throw new RuntimeException("Access denied. You can only view your own notifications.");
        }

        return ResponseEntity.ok(notification);
    }

    //  User can view their own notifications
    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<NotificationResponse>> getMyNotifications(
            @RequestHeader(value = "X-User-Id", required = false) Long userIdFromGateway) {

        log.info("REST request to get my notifications");

        if (userIdFromGateway == null) {
            throw new RuntimeException("User not authenticated");
        }

        List<NotificationResponse> notifications = notificationService.getNotificationsByUser(userIdFromGateway);
        return ResponseEntity.ok(notifications);
    }

    //  ADMIN only - Get notifications by user
    @GetMapping("/user/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<NotificationResponse>> getNotificationsByUser(@PathVariable Long userId) {
        log.info("REST request to get notifications for user: {}", userId);
        List<NotificationResponse> notifications = notificationService.getNotificationsByUser(userId);
        return ResponseEntity.ok(notifications);
    }

    //  ADMIN only - Get notifications by order
    @GetMapping("/order/{orderId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<NotificationResponse>> getNotificationsByOrder(@PathVariable Long orderId) {
        log.info("REST request to get notifications for order: {}", orderId);
        List<NotificationResponse> notifications = notificationService.getNotificationsByOrder(orderId);
        return ResponseEntity.ok(notifications);
    }

    //  ADMIN only - Get all notifications
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<NotificationResponse>> getAllNotifications() {
        log.info("REST request to get all notifications");
        List<NotificationResponse> notifications = notificationService.getAllNotifications();
        return ResponseEntity.ok(notifications);
    }

    //  User can resend their own notification, ADMIN can resend any
    @PostMapping("/{id}/resend")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<NotificationResponse> resendNotification(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) Long userIdFromGateway) {

        log.info("REST request to resend notification: {}", id);

        if (userIdFromGateway == null) {
            throw new RuntimeException("User not authenticated");
        }

        NotificationResponse notification = notificationService.getNotificationById(id);

        // Check if user is authorized
        boolean isAdmin = SecurityContextHolder.getContext().getAuthentication()
                .getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        if (!notification.getUserId().equals(userIdFromGateway) && !isAdmin) {
            throw new RuntimeException("Access denied. You can only resend your own notifications.");
        }

        NotificationResponse response = notificationService.resendNotification(id);
        return ResponseEntity.ok(response);
    }
}