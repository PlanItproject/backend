package com.trip.planit.Notification.repository;

import com.trip.planit.Notification.entity.NotificationEntity;
import com.trip.planit.Notification.model.NotificationType;
import com.trip.planit.User.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 알림 조회는 모두 "로그인 사용자 본인" 범위로 한정한다.
 * 기존: findAll / findByType / findByCreatedAtBetween 이 모든 사용자의 알림을 반환 (1,000명분 20,000건 노출)
 */
public interface NotificationRepository extends JpaRepository<NotificationEntity, Long> {

    List<NotificationEntity> findByUserAndIsReadFalse(User user);

    @Query("select n from NotificationEntity n join fetch n.user where n.user.userId = :userId and n.isRead = false order by n.id desc")
    List<NotificationEntity> findUnreadByUserId(@Param("userId") Long userId);

    @Query("select n from NotificationEntity n join fetch n.user where n.user.userId = :userId order by n.id desc")
    List<NotificationEntity> findAllByUserId(@Param("userId") Long userId);

    // 페이지 조회: (user_id) 인덱스 + PK 역순으로 해당 사용자 알림만 읽는다
    @Query(value = "select n from NotificationEntity n where n.user.userId = :userId order by n.id desc",
           countQuery = "select count(n) from NotificationEntity n where n.user.userId = :userId")
    Page<NotificationEntity> findPageByUserId(@Param("userId") Long userId, Pageable pageable);

    @Query("select n from NotificationEntity n join fetch n.user where n.user.userId = :userId and n.type = :type order by n.id desc")
    List<NotificationEntity> findByUserIdAndType(@Param("userId") Long userId, @Param("type") NotificationType type);

    @Query("select n from NotificationEntity n join fetch n.user where n.user.userId = :userId and n.createdAt >= :start and n.createdAt < :end order by n.id desc")
    List<NotificationEntity> findByUserIdAndCreatedAtBetween(@Param("userId") Long userId,
                                                             @Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
}
