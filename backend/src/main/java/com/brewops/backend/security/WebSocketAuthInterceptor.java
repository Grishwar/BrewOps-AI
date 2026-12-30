
package com.brewops.backend.security;

import java.util.List;
import java.util.Objects;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

import com.brewops.backend.entity.User;
import com.brewops.backend.repository.UserRepository;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;

@Component
public class WebSocketAuthInterceptor implements ChannelInterceptor {

    private final JwtService jwtService;
    private final UserRepository userRepository;

    public WebSocketAuthInterceptor(
            JwtService jwtService,
            UserRepository userRepository) {

        this.jwtService = jwtService;
        this.userRepository = userRepository;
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

        if (StompCommand.CONNECT.equals(command)) {

            try {

                // Read JWT from STOMP Authorization header
                String authorization =
                        accessor.getFirstNativeHeader("Authorization");

                if (authorization == null ||
                        !authorization.startsWith("Bearer ")) {

                    throw new JwtException(
                            "Missing WebSocket JWT");
                }

                String token = authorization
                        .substring(7)
                        .trim();

                if (token.isBlank()) {
                    throw new JwtException(
                            "Empty WebSocket JWT");
                }

                // Validate token signature and claims
                Claims claims = jwtService.extractClaims(token);

                String email = claims.getSubject();

                Long tokenVersion =
                        claims.get("tokenVersion", Long.class);

                // Load current user from database
                User user = userRepository
                        .findByEmailIgnoreCase(email)
                        .orElseThrow(() ->
                                new JwtException("User not found"));

                // Reject inactive accounts
                if (!user.isActive()) {
                    throw new JwtException(
                            "User account is inactive");
                }

                // Check token revocation
                if (!Objects.equals(
                        tokenVersion,
                        user.getTokenVersion())) {

                    throw new JwtException(
                            "WebSocket token has been revoked");
                }

                // Always use the current database role
                String currentRole = user.getRole().getName();

                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(
                                user.getEmail(),
                                null,
                                List.of(
                                        new SimpleGrantedAuthority(
                                                "ROLE_" + currentRole
                                        )
                                )
                        );

                // Associate authenticated user with STOMP session
                accessor.setUser(authentication);

            } catch (JwtException | IllegalArgumentException exception) {

                throw new IllegalArgumentException(
                        "WebSocket authentication failed",
                        exception
                );
            }
        }

        return message;
    }
}
