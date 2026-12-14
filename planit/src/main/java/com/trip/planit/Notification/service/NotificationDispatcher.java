package com.trip.planit.Notification.service;

import com.trip.planit.Notification.model.NotificationType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * 알림(FCM) 발송을 요청 스레드에서 분리한다.
 * 기존: 댓글 저장 후 동기로 FCM 호출 → 외부 API 지연이 응답 시간에 그대로 더해지고,
 *       FCM 실패/토큰 없음 예외가 댓글 API 500 으로 전파됨(댓글은 이미 저장된 상태).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationDispatcher {

    private final NotificationService notificationService;

    @Async
    public void dispatch(String message, Long targetUserId, NotificationType type) {
        try {
            notificationService.sendNotification(message, targetUserId, type);
        } catch (Exception e) {
            log.warn("알림 발송 실패 (userId={}, type={}): {}", targetUserId, type, e.getMessage());
        }
    }
}
