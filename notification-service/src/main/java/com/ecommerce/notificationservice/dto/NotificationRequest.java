package com.ecommerce.notificationservice.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class NotificationRequest {

    @NotNull(message = "User ID is required")
    private Long userId;

    private Long orderId;

    @NotNull(message = "Message is required")
    private String message;

    private String type = "ORDER_CONFIRMATION";

    private String channel = "EMAIL";
}