package com.trip.planit.User.config;

import com.trip.planit.Chat.controller.CustomHandshakeInterceptor;
import com.trip.planit.Chat.controller.CustomHandshakeHandler;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // 엔드포인트 등록, SockJS fallback 활성화
        // SPA 포워딩 컨트롤러(/**/{path})보다 먼저 매칭되도록 우선순위 지정.
        // 기존: /ws/info, /ws/{server}/{session}/websocket 이 index.html 로 포워딩되어 WebSocket 연결 자체가 불가능
        registry.setOrder(org.springframework.core.Ordered.HIGHEST_PRECEDENCE);
        registry.addEndpoint("/ws")
            .setAllowedOriginPatterns("*")
//                .setAllowedOriginPatterns("http://localhost:63342", "http://localhost:5173", "http://54.206.71.88:9090/")
                .addInterceptors(new CustomHandshakeInterceptor()) // 인증 정보를 attributes에 저장
                .setHandshakeHandler(new CustomHandshakeHandler())    // 저장된 principal을 반환하도록 함
                .withSockJS();
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker( "/topic");    // 구독 경로
//        registry.setApplicationDestinationPrefixes("/pub");   // 발행 경로\    registry.setApplicationDestinationPrefixes("/app");   // ← changed from "/pub" to "/app"
        registry.setApplicationDestinationPrefixes("/app");   // ← changed from "/pub" to "/app"
        registry.setUserDestinationPrefix("/user");           // 사용자 대상 경로
    }
}
