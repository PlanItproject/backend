package com.trip.planit.Chat.dto;

import java.time.LocalDateTime;

/**
 * 오픈채팅방 목록 응답.
 * 기존: ChatRoom 엔티티를 그대로 직렬화 → 방마다 메시지 전체 + 참가자의 User(password 해시, email, fcmToken) 노출,
 *       Hibernate 프록시 직렬화 실패로 응답 JSON 이 중간에 잘림(HTTP 200 인데 파싱 불가).
 */
public record OpenChatRoomSummary(Long chatRoomId, String roomName, Long creatorId,
                                  LocalDateTime createdAt, Long participantCount) {
}
