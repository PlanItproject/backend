package com.trip.planit.User.config;

import com.trip.planit.Chat.security.ChatAuthorizationInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketSecurityConfig implements WebSocketMessageBrokerConfigurer {

    private final ChatAuthorizationInterceptor chatAuthorizationInterceptor;

    public WebSocketSecurityConfig(ChatAuthorizationInterceptor chatAuthorizationInterceptor) {
        this.chatAuthorizationInterceptor = chatAuthorizationInterceptor;
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(chatAuthorizationInterceptor);
    }
}
