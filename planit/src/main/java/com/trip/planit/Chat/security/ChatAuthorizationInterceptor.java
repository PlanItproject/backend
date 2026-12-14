package com.trip.planit.Chat.security;

import com.trip.planit.Chat.service.OpenChatService;
import org.springframework.context.annotation.Lazy;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

import java.security.Principal;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * STOMP 인바운드 인가.
 * - 인증 안 된 세션의 CONNECT/SUBSCRIBE/SEND 거부
 *   (기존: 사용자 정보가 없으면 "anonymousUser" 로 채워 그대로 통과)
 * - /topic/chatrooms/{roomId}[/participants] 구독은 현재 참여자만 허용
 *   (기존: 아무 방이나 구독해 메시지 수신 가능)
 */
@Component
public class ChatAuthorizationInterceptor implements ChannelInterceptor {

    public static final String ROOM_TOPIC_PREFIX = "/topic/chatrooms/";
    private static final Pattern ROOM_TOPIC = Pattern.compile("^/topic/chatrooms/(\\d+)(/participants)?$");

    private final OpenChatService openChatService;

    public ChatAuthorizationInterceptor(@Lazy OpenChatService openChatService) {
        this.openChatService = openChatService;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor acc = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (acc == null || acc.getCommand() == null) {
            return message;
        }
        StompCommand cmd = acc.getCommand();
        if (cmd != StompCommand.CONNECT && cmd != StompCommand.SUBSCRIBE && cmd != StompCommand.SEND) {
            return message;
        }
        Principal user = acc.getUser();
        if (user == null || "anonymousUser".equals(user.getName())) {
            throw new MessageDeliveryException("인증되지 않은 WebSocket 세션입니다.");
        }
        if (cmd == StompCommand.SUBSCRIBE && acc.getDestination() != null) {
            String dest = acc.getDestination();
            if (dest.startsWith(ROOM_TOPIC_PREFIX)) {
                Matcher m = ROOM_TOPIC.matcher(dest);
                if (!m.matches() || !openChatService.isActiveParticipantByEmail(Long.valueOf(m.group(1)), user.getName())) {
                    throw new AccessDeniedException("참여 중인 채팅방만 구독할 수 있습니다.");
                }
            }
        }
        return message;
    }
}
