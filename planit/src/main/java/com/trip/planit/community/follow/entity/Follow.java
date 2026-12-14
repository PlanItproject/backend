package com.trip.planit.community.follow.entity;

import com.trip.planit.User.entity.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@Table(indexes = @Index(name = "idx_follow_follower_following", columnList = "follower_id, following_id"))
public class Follow {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "follower_id", nullable = false) // 팔로우를 한 사람
    private User follower;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "following_id", nullable = false) // 팔로우 당한 사람
    private User following;

    private LocalDateTime createdAt = LocalDateTime.now();


}
