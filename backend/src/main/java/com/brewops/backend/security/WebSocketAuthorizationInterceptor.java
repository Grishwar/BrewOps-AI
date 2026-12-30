
package com.brewops.backend.security;

import java.security.Principal;
import java.util.Set;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

@Component
public class WebSocketAuthorizationInterceptor
        implements ChannelInterceptor {

    private static final Set<String> ENTERPRISE_ROLES = Set.of(
            "ROLE_SUPER_ADMIN",
            "ROLE_BRANCH_MANAGER",
            "ROLE_STAFF",
            "ROLE_BUSINESS_ANALYST"
    );

    private final WebSocketAuthInterceptor authenticationInterceptor;

    public WebSocketAuthorizationInterceptor(
            WebSocketAuthInterceptor authenticationInterceptor) {

        this.authenticationInterceptor = authenticationInterceptor;
    }

    @Override
    public Message<?> preSend(
            Message<?> message,
            MessageChannel channel) {

        StompHeaderAccessor accessor =
                MessageHeaderAccessor.getAccessor(
                        message,
                        StompHeaderAccessor.class
                );

        if (accessor == null) {
            return message;
        }

        StompCommand command = accessor.getCommand();

        // Validate JWT when the client connects.
        if (StompCommand.CONNECT.equals(command)) {
            return authenticationInterceptor.preSend(message, channel);
        }

        // Validate authenticated identity for subsequent messages.
        Principal principal = accessor.getUser();

        if (!(principal instanceof Authentication authentication)
                || !authentication.isAuthenticated()) {

            throw new AccessDeniedException(
                    "WebSocket authentication is required");
        }

        String role = authentication.getAuthorities()
                .stream()
                .map(authority -> authority.getAuthority())
                .findFirst()
                .orElse("");

        String destination = accessor.getDestination();

        if (StompCommand.SUBSCRIBE.equals(command)) {

            if (destination == null) {
                throw new AccessDeniedException(
                        "Subscription destination is required");
            }

            // User-specific notification queue.
            if (destination.equals("/user/queue/notifications")
                    || destination.equals("/user/queue/notifications/")) {
                return message;
            }

            // Customers cannot subscribe to enterprise topics.
            if (destination.startsWith("/topic/")) {

                if (!ENTERPRISE_ROLES.contains(role)) {
                    throw new AccessDeniedException(
                            "Customers cannot subscribe to enterprise topics");
                }

                // Shared topics are currently limited to enterprise users.
                return message;
            }

            throw new AccessDeniedException(
                    "Subscription destination is not permitted");
        }

        if (StompCommand.SEND.equals(command)) {

            // Clients cannot publish directly to broker destinations.
            if (destination == null
                    || destination.startsWith("/topic/")
                    || destination.startsWith("/queue/")
                    || destination.startsWith("/user/")) {

                throw new AccessDeniedException(
                        "Direct publishing to notification destinations is forbidden");
            }

            // No client-to-server application messaging is required yet.
            throw new AccessDeniedException(
                    "Client messaging is not enabled");
        }

        return message;
    }
}
