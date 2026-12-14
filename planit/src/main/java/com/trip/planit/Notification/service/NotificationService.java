package com.trip.planit.Notification.service;

import com.trip.planit.Notification.dto.NotificationDto;
import com.trip.planit.Notification.entity.NotificationEntity;
import com.trip.planit.Notification.exception.NotificationException;
import com.trip.planit.Notification.strategy.NotificationSenderFactory;
import com.trip.planit.Notification.model.Notification;
import com.trip.planit.Notification.model.NotificationType;
import com.trip.planit.Notification.repository.NotificationRepository;
import com.trip.planit.User.entity.User;
import com.trip.planit.User.repository.UserRepository;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationService {
    private final NotificationSenderFactory notificationSenderFactory;
    private final UserRepository userRepository;
    private final NotificationRepository notificationRepository;

    public void sendNotification(String message, Long userId, NotificationType type) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotificationException("User not found"));

        String userToken = user.getFcmToken();
        if (userToken == null || userToken.isEmpty()) {
            throw new NotificationException("User has no FCM token registered");
        }

        Notification notification = new Notification(
                message,
                type,
                notificationSenderFactory.createSender(type),
                userToken
        );

        notification.send();

        NotificationEntity notificationEntity = NotificationEntity.builder()
                .user(user)
                .message(message)
                .isRead(false)
                .type(type)
                .createdAt(LocalDateTime.now())
                .targetToken(userToken)
                .build();

        notificationRepository.save(notificationEntity);
    }

    @Transactional
    public void markNotificationAsRead(Long notificationId, com.trip.planit.global.auth.AuthUser user) {
        NotificationEntity notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new NotificationException("Notification not found"));
        user.checkOwner(notification.getUser().getUserId()); // 본인 알림만 (아니면 403)
        if (!notification.isRead()) {
            notification.setRead(true);
            notificationRepository.save(notification);
        }
    }

    public List<NotificationDto> getUnreadNotifications(User user) {
        return notificationRepository.findByUserAndIsReadFalse(user).stream()
                .map(notification -> NotificationDto.builder()
                        .id(notification.getId())
                        .message(notification.getMessage())
                        .type(notification.getType())
                        .createdAt(notification.getCreatedAt())
                        .isRead(notification.isRead())
                        .build())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<NotificationDto> getMyNotifications(Long userId, Integer page, Integer size) {
        List<NotificationEntity> list = (page == null || size == null)
                ? notificationRepository.findAllByUserId(userId)
                : notificationRepository.findPageByUserId(userId, org.springframework.data.domain.PageRequest.of(page, Math.min(size, 100))).getContent();
        return list.stream().map(this::convertToDto).toList();
    }

    @Transactional(readOnly = true)
    public List<NotificationDto> getMyUnreadNotifications(Long userId) {
        return notificationRepository.findUnreadByUserId(userId).stream().map(this::convertToDto).toList();
    }

    @Transactional(readOnly = true)
    public List<NotificationDto> getMyNotificationsByType(Long userId, NotificationType type) {
        return notificationRepository.findByUserIdAndType(userId, type).stream().map(this::convertToDto).toList();
    }

    public Long getUserIdByNickname(String nickname) {
        return userRepository.findByNickname(nickname)
                .orElseThrow(() -> new RuntimeException("User not found"))
                .getUserId();
    }

    private NotificationDto convertToDto(NotificationEntity entity) {
        return NotificationDto.builder()
                .id(entity.getId())
                .message(entity.getMessage())
                .type(entity.getType())
                .createdAt(entity.getCreatedAt())
                .isRead(entity.isRead())
                .nickname(entity.getUser().getNickname()) // 추가
                .build();
    }

    @Transactional(readOnly = true)
    public List<NotificationDto> getMyNotificationsByDate(Long userId, LocalDate date) {
        return notificationRepository.findByUserIdAndCreatedAtBetween(userId, date.atStartOfDay(), date.plusDays(1).atStartOfDay())
                .stream().map(this::convertToDto).toList();
    }
}
