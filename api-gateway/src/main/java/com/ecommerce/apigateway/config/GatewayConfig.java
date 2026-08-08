package com.ecommerce.apigateway.config;

import com.ecommerce.apigateway.filter.AuthenticationFilter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GatewayConfig {

    @Autowired
    private AuthenticationFilter authenticationFilter;

    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        return builder.routes()
                // User Service
                .route("user-service", r -> r
                        .path("/api/users/**")
                        .filters(f -> f
                                .filter(authenticationFilter)
                                .circuitBreaker(config -> config
                                        .setName("userServiceCB")
                                        .setFallbackUri("forward:/fallback/user-service"))
                        )
                        .uri("lb://USER-SERVICE"))

                // Product Service
                .route("product-service", r -> r
                        .path("/api/products/**")
                        .filters(f -> f
                                .filter(authenticationFilter)
                                .circuitBreaker(config -> config
                                        .setName("productServiceCB")
                                        .setFallbackUri("forward:/fallback/product-service"))
                        )
                        .uri("lb://PRODUCT-SERVICE"))

                // Order Service
                .route("order-service", r -> r
                        .path("/api/orders/**")
                        .filters(f -> f
                                .filter(authenticationFilter)
                                .circuitBreaker(config -> config
                                        .setName("orderServiceCB")
                                        .setFallbackUri("forward:/fallback/order-service"))
                        )
                        .uri("lb://ORDER-SERVICE"))

                // Payment Service
                .route("payment-service", r -> r
                        .path("/api/payments/**")
                        .filters(f -> f
                                .filter(authenticationFilter)
                                .circuitBreaker(config -> config
                                        .setName("paymentServiceCB")
                                        .setFallbackUri("forward:/fallback/payment-service"))
                        )
                        .uri("lb://PAYMENT-SERVICE"))

                // Notification Service
                .route("notification-service", r -> r
                        .path("/api/notifications/**")
                        .filters(f -> f
                                .filter(authenticationFilter)
                                .circuitBreaker(config -> config
                                        .setName("notificationServiceCB")
                                        .setFallbackUri("forward:/fallback/notification-service"))
                        )
                        .uri("lb://NOTIFICATION-SERVICE"))
                .build();
    }
}