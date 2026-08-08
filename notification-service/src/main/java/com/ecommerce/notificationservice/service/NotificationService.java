package com.ecommerce.notificationservice.service;

import com.ecommerce.notificationservice.dto.NotificationRequest;
import com.ecommerce.notificationservice.dto.NotificationResponse;
import com.ecommerce.notificationservice.entity.Notification;
import com.ecommerce.notificationservice.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final NotificationRepository notificationRepository;

    @Value("${notification.email.enabled:true}")
    private boolean emailEnabled;

    @Value("${notification.sms.enabled:true}")
    private boolean smsEnabled;

    @Transactional
    public NotificationResponse sendNotification(NotificationRequest request) {
        log.info("Sending notification to user: {}, type: {}", request.getUserId(), request.getType());

        // Create notification record
        Notification notification = new Notification();
        notification.setUserId(request.getUserId());
        notification.setOrderId(request.getOrderId());
        notification.setType(request.getType());
        notification.setMessage(request.getMessage());
        notification.setChannel(request.getChannel());
        notification.setStatus("SENT");

        // Simulate sending based on channel
        boolean sent = simulateSend(request.getChannel(), request.getMessage(), request.getUserId());

        if (sent) {
            notification.setStatus("SENT");
            notification.setSentAt(LocalDateTime.now());
            log.info("Notification sent successfully to user: {}", request.getUserId());
        } else {
            notification.setStatus("FAILED");
            log.warn("Notification failed to send to user: {}", request.getUserId());
        }

        Notification savedNotification = notificationRepository.save(notification);
        log.info("Notification saved with ID: {}", savedNotification.getId());

        // Log the notification for visibility
        logNotification(savedNotification);

        return convertToResponse(savedNotification);
    }

    public NotificationResponse getNotificationById(Long id) {
        log.info("Fetching notification by ID: {}", id);
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Notification not found with ID: " + id));
        return convertToResponse(notification);
    }

    public List<NotificationResponse> getNotificationsByUser(Long userId) {
        log.info("Fetching notifications for user: {}", userId);
        return notificationRepository.findByUserId(userId)
                .stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    public List<NotificationResponse> getNotificationsByOrder(Long orderId) {
        log.info("Fetching notifications for order: {}", orderId);
        return notificationRepository.findByOrderId(orderId)
                .stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    public List<NotificationResponse> getAllNotifications() {
        log.info("Fetching all notifications");
        return notificationRepository.findAll()
                .stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public NotificationResponse resendNotification(Long id) {
        log.info("Resending notification with ID: {}", id);

        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Notification not found with ID: " + id));

        boolean sent = simulateSend(notification.getChannel(), notification.getMessage(), notification.getUserId());

        if (sent) {
            notification.setStatus("SENT");
            notification.setSentAt(LocalDateTime.now());
            log.info("Notification resent successfully for ID: {}", id);
        } else {
            notification.setStatus("FAILED");
            log.warn("Notification resend failed for ID: {}", id);
        }

        Notification updatedNotification = notificationRepository.save(notification);
        return convertToResponse(updatedNotification);
    }

    // Simulate sending notification via different channels
    private boolean simulateSend(String channel, String message, Long userId) {
        // 90% success rate for simulation
        boolean success = Math.random() < 0.9;

        if (success) {
            String formattedMessage = formatNotification(channel, message, userId);
            log.info("📧 SIMULATED {} SENT:", channel);
            log.info("=================================");
            log.info("{}", formattedMessage);
            log.info("=================================");
        } else {
            log.error("❌ SIMULATED {} SEND FAILED for user: {}", channel, userId);
        }

        return success;
    }

    private String formatNotification(String channel, String message, Long userId) {
        return String.format("""
                Channel: %s
                User ID: %d
                Message: %s
                Sent at: %s
                """, channel, userId, message, LocalDateTime.now());
    }

    private void logNotification(Notification notification) {
        log.info("\n📬 NOTIFICATION RECORD:\n" +
                "=================================\n" +
                "ID: " + notification.getId() + "\n" +
                "User ID: " + notification.getUserId() + "\n" +
                "Order ID: " + notification.getOrderId() + "\n" +
                "Type: " + notification.getType() + "\n" +
                "Channel: " + notification.getChannel() + "\n" +
                "Status: " + notification.getStatus() + "\n" +
                "Message: " + notification.getMessage() + "\n" +
                "================================="
        );
    }

    private NotificationResponse convertToResponse(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getUserId(),
                notification.getOrderId(),
                notification.getType(),
                notification.getMessage(),
                notification.getChannel(),
                notification.getStatus(),
                notification.getSentAt(),
                notification.getCreatedAt()
        );
    }
}