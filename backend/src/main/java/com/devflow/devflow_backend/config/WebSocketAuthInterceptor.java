
package com.devflow.devflow_backend.config;

import com.devflow.devflow_backend.service.JwtService;
import com.devflow.devflow_backend.repository.UserRepository;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Component;

import java.security.Principal;
import java.util.List;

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

            List<String> authorization =
                    accessor.getNativeHeader("Authorization");

            if (authorization == null || authorization.isEmpty()) {
                throw new IllegalArgumentException(
                        "Missing Authorization header"
                );
            }

            String authHeader = authorization.get(0);

            if (!authHeader.startsWith("Bearer ")) {
                throw new IllegalArgumentException(
                        "Invalid Authorization header"
                );
            }

            String token = authHeader.substring(7);
            String email = jwtService.extractEmail(token);

            if (!jwtService.isTokenValid(token, email)) {
                throw new IllegalArgumentException(
                        "Invalid or expired JWT token"
                );
            }

            userRepository.findByEmail(email)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "User not found"
                    ));

            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(
                            email,
                            null,
                            List.of()
                    );

            accessor.setUser(authentication);
        }

        if (StompCommand.SUBSCRIBE.equals(command)
                || StompCommand.SEND.equals(command)) {

            Principal principal = accessor.getUser();

            if (principal == null) {
                throw new IllegalArgumentException(
                        "Authentication required"
                );
            }

            String destination = accessor.getDestination();

            if (destination == null) {
                throw new IllegalArgumentException(
                        "Missing destination"
                );
            }

            if (StompCommand.SUBSCRIBE.equals(command)) {
                if (!destination.equals("/user/queue/notifications")
                        && !destination.equals("/topic/test")) {
                    throw new IllegalArgumentException(
                            "Subscription destination not allowed"
                    );
                }
            }

            if (StompCommand.SEND.equals(command)) {
                if (!destination.startsWith("/app/")) {
                    throw new IllegalArgumentException(
                            "Send destination not allowed"
                    );
                }
            }
        }

        return message;
    }
}
