package com.trip.planit.Notification.repository;

import com.trip.planit.Notification.entity.NotificationEntity;
import com.trip.planit.Notification.model.NotificationType;
import com.trip.planit.User.entity.User;
import java.time.LocalDateTime;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface NotificationRepository extends JpaRepository<NotificationEntity, Long> {
    List<NotificationEntity> findByUserAndIsReadFalse(User user);

    List<NotificationEntity> findByCreatedAtBetween(LocalDateTime start, LocalDateTime end);

    List<NotificationEntity> findByType(NotificationType type);


    @Query("select n from NotificationEntity n join fetch n.user order by n.id desc")
    List<NotificationEntity> findAllWithUser();

    @Query(value = "select n from NotificationEntity n join fetch n.user order by n.id desc",
           countQuery = "select count(n) from NotificationEntity n")
    Page<NotificationEntity> findPageWithUser(Pageable pageable);

    @Query("select n from NotificationEntity n join fetch n.user where n.type = :type order by n.id desc")
    List<NotificationEntity> findByTypeWithUser(@Param("type") NotificationType type);

    @Query("select n from NotificationEntity n join fetch n.user where n.createdAt >= :start and n.createdAt < :end order by n.id desc")
    List<NotificationEntity> findByCreatedAtBetweenWithUser(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
}
