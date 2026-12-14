package com.trip.planit.Notification.entity;

import com.trip.planit.Notification.model.NotificationType;
import com.trip.planit.User.entity.User;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(indexes = {
        @Index(name = "idx_noti_user_read", columnList = "user_id, is_read"),
        @Index(name = "idx_noti_type", columnList = "type"),
        @Index(name = "idx_noti_created_at", columnList = "created_at")
})
public class NotificationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    private String message;

    private boolean isRead;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NotificationType type;

    private LocalDateTime createdAt;

    private String targetToken;
}
