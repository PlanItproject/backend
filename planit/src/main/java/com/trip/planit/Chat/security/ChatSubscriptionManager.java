package com.trip.planit.Chat.security;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessageType;
import org.springframework.messaging.simp.user.SimpSession;
import org.springframework.messaging.simp.user.SimpSubscription;
import org.springframework.messaging.simp.user.SimpUser;
import org.springframework.messaging.simp.user.SimpUserRegistry;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Component;

/**
 * 강퇴된 사용자의 채팅방 구독을 서버에서 강제로 해제한다.
 * 기존: 강퇴해도 구독이 남아 있어, 사용자가 스스로 나가지 않으면 이후 메시지를 계속 수신.
 */
@Slf4j
@Component
public class ChatSubscriptionManager {

    private final SimpUserRegistry userRegistry;
    private final MessageChannel brokerChannel;

    public ChatSubscriptionManager(SimpUserRegistry userRegistry,
                                   @Qualifier("brokerChannel") MessageChannel brokerChannel) {
        this.userRegistry = userRegistry;
        this.brokerChannel = brokerChannel;
    }

    /** @return 해제한 구독 수 */
    public int unsubscribeFromRoom(String principalName, Long roomId) {
        SimpUser user = userRegistry.getUser(principalName);
        if (user == null) {
            return 0;
        }
        String prefix = ChatAuthorizationInterceptor.ROOM_TOPIC_PREFIX + roomId;
        int count = 0;
        for (SimpSession session : user.getSessions()) {
            for (SimpSubscription sub : session.getSubscriptions()) {
                String dest = sub.getDestination();
                if (dest.equals(prefix) || dest.startsWith(prefix + "/")) {
                    SimpMessageHeaderAccessor acc = SimpMessageHeaderAccessor.create(SimpMessageType.UNSUBSCRIBE);
                    acc.setSessionId(session.getId());
                    acc.setSubscriptionId(sub.getId());
                    acc.setLeaveMutable(true);
                    brokerChannel.send(MessageBuilder.createMessage(new byte[0], acc.getMessageHeaders()));
                    count++;
                }
            }
        }
        log.info("강퇴로 구독 {}건 해제 (roomId={})", count, roomId);
        return count;
    }
}
