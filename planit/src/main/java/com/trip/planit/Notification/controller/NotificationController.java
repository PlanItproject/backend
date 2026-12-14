package com.trip.planit.Notification.controller;

import com.trip.planit.global.auth.AuthUser;
import com.trip.planit.global.auth.LoginUser;

import com.trip.planit.Notification.dto.NotificationDto;
import com.trip.planit.Notification.dto.RequestDto;
import com.trip.planit.Notification.model.NotificationType;
import com.trip.planit.Notification.service.NotificationService;
import com.trip.planit.User.apiPayload.exception.ApiResponse;
import com.trip.planit.User.entity.User;
import com.trip.planit.User.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/notifications")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:5173", allowCredentials = "true")
public class NotificationController {

    private final NotificationService notificationService;
    private final UserService userService;

    //    읽음처리
    @PatchMapping("/{notificationId}/read")
    @Operation(summary = "읽음 처리", description = "본인 알림을 읽음 처리합니다. 남의 알림이면 403")
    public ResponseEntity<Void> markAsRead(@PathVariable Long notificationId, @LoginUser AuthUser user) {
        notificationService.markNotificationAsRead(notificationId, user);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/unread")
    @Operation(summary = "내 읽지 않은 알림 조회", description = "로그인 사용자의 읽지 않은 알림")
    public ResponseEntity<List<NotificationDto>> getMyUnreadNotifications(@LoginUser AuthUser user) {
        return ResponseEntity.ok(notificationService.getMyUnreadNotifications(user.id()));
    }

    // 기존 경로 호환: 경로의 userId 가 로그인 사용자와 다르면 403
    @GetMapping("/unread/{userId}")
    @Operation(summary = "읽지 않은 알림 조회", description = "본인 userId 만 허용 (아니면 403). 새 코드는 /notifications/unread 사용")
    public ResponseEntity<List<NotificationDto>> getUnreadNotifications(@PathVariable Long userId, @LoginUser AuthUser user) {
        user.checkOwner(userId);
        return ResponseEntity.ok(notificationService.getMyUnreadNotifications(user.id()));
    }

    // 테스트 발송: 관리자 전용 (SecurityConfig 에서 ROLE_Admin 으로 제한)
    @PostMapping("/test-send/reply")
    @Operation(summary = "테스트 알림(댓글)", description = "관리자 전용 테스트 알림 발송 (댓글)")
    public ResponseEntity<Void> sendReplyTestNotification(@RequestParam Long userId, @RequestParam String message) {
        notificationService.sendNotification(message, userId, NotificationType.REPLY);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/test-send/chat")
    @Operation(summary = "테스트 알림(채팅)", description = "관리자 전용 테스트 알림 발송 (채팅)")
    public ResponseEntity<Void> sendChatTestNotification(@RequestParam Long userId, @RequestParam String message) {
        notificationService.sendNotification(message, userId, NotificationType.CHAT);
        return ResponseEntity.ok().build();
    }

    // FCM 토큰은 로그인 사용자 본인 것만 갱신. 본문 userId 가 다르면 403 (기존: 남의 토큰을 내 기기로 바꿔 알림 가로채기 가능)
    @PostMapping("/update-fcm-token")
    @Operation(summary = "fcm 토큰 업데이트", description = "로그인 사용자의 fcm 토큰 저장")
    public ApiResponse<?> updateFcmToken(@RequestBody RequestDto request, @LoginUser AuthUser user) {
        if (request.getUserId() != null) {
            user.checkOwner(request.getUserId());
        }
        userService.updateFcmToken(user.id(), request.getFcmToken());
        return ApiResponse.onSuccess("FCM 토큰 업데이트 성공");
    }

    @GetMapping
    @Operation(summary = "내 알림 조회", description = "로그인 사용자의 알림 (선택: ?page=0&size=20)")
    public ResponseEntity<List<NotificationDto>> getAllNotifications(@RequestParam(required = false) Integer page,
                                                                     @RequestParam(required = false) Integer size,
                                                                     @LoginUser AuthUser user) {
        return ResponseEntity.ok(notificationService.getMyNotifications(user.id(), page, size));
    }

    @GetMapping("/date")
    @Operation(summary = "날짜 별 내 알림 조회", description = "날짜 별 알림 조회 ex) 20250430")
    public ResponseEntity<List<NotificationDto>> getByDate(@RequestParam("date") String date, @LoginUser AuthUser user) {
        LocalDate parsedDate = LocalDate.parse(date, DateTimeFormatter.BASIC_ISO_DATE); // yyyyMMdd
        return ResponseEntity.ok(notificationService.getMyNotificationsByDate(user.id(), parsedDate));
    }

    @GetMapping("/type")
    @Operation(summary = "유형 별 내 알림 조회", description = "알림/댓글 기준 별 알림 조회")
    public ResponseEntity<List<NotificationDto>> getByType(@RequestParam NotificationType type, @LoginUser AuthUser user) {
        return ResponseEntity.ok(notificationService.getMyNotificationsByType(user.id(), type));
    }

    @GetMapping("/nickname")
    @Operation(summary = "닉네임 별 조회", description = "닉네임 별 알림 조회")
    public ResponseEntity<Long> getUserIdByNickname(@RequestParam String nickname) {
        return ResponseEntity.ok(notificationService.getUserIdByNickname(nickname));
    }
}
