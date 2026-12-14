package com.hotel.chain.config;

import com.hotel.chain.security.CustomUserDetails;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.SimpMessageType;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(new ChannelInterceptor() {
            @Override
            public Message<?> preSend(Message<?> message, MessageChannel channel) {
                StompHeaderAccessor headers = StompHeaderAccessor.wrap(message);
                if (headers.getMessageType() != SimpMessageType.SUBSCRIBE) return message;
                String destination = headers.getDestination();
                if (destination == null || !destination.startsWith("/topic/branch/")) return message;
                String[] parts = destination.split("/");
                if (parts.length != 5 || !("rooms".equals(parts[4]) || "notifications".equals(parts[4]))
                    || !(headers.getUser() instanceof Authentication authentication)
                    || !(authentication.getPrincipal() instanceof CustomUserDetails user)
                    || user.getBranchId() == null
                    || !parts[3].equals(user.getBranchId().toString())
                    || !canSubscribeBranchTopic(user, parts[4])) {
                    throw new AccessDeniedException("Không có quyền theo dõi trạng thái chi nhánh này.");
                }
                return message;
            }
        });
    }

    private boolean canSubscribeBranchTopic(CustomUserDetails user, String topicType) {
        return user.getAuthorities().stream().anyMatch(authority -> {
            String role = authority.getAuthority();
            if ("ROLE_RECEPTIONIST".equals(role) || "ROLE_MANAGER".equals(role)) {
                return true;
            }
            return "ROLE_HOUSEKEEPER".equals(role) && "rooms".equals(topicType);
        });
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        // Topic cho broadcast (toàn phòng, chi nhánh), Queue cho gửi riêng từng user
        registry.enableSimpleBroker("/topic", "/queue");
        registry.setApplicationDestinationPrefixes("/app");
        registry.setUserDestinationPrefix("/user");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // STOMP endpoint qua SockJS
        registry.addEndpoint("/ws").withSockJS();
    }
}
