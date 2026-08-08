package com.ecommerce.productservice.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Component
@Slf4j
public class GatewayHeaderAuthenticationFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        // Get user info from Gateway headers
        String userId = request.getHeader("X-User-Id");
        String userRole = request.getHeader("X-User-Role");
        String userEmail = request.getHeader("X-User-Email");

        if (userId != null && !userId.isEmpty()) {
            log.debug("Authenticating user from Gateway headers: userId={}, role={}", userId, userRole);

            // Create authorities based on role
            List<SimpleGrantedAuthority> authorities = new ArrayList<>();
            if (userRole != null && !userRole.isEmpty()) {
                authorities.add(new SimpleGrantedAuthority(userRole));
            } else {
                // Default role if not provided
                authorities.add(new SimpleGrantedAuthority("ROLE_USER"));
            }

            // Create authentication token
            UsernamePasswordAuthenticationToken authToken =
                    new UsernamePasswordAuthenticationToken(userEmail != null ? userEmail : userId, null, authorities);

            // Set in SecurityContext
            SecurityContextHolder.getContext().setAuthentication(authToken);
        } else {
            log.debug("No user authentication headers found. Request may be unauthenticated.");
        }

        filterChain.doFilter(request, response);
    }
}
