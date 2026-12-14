package com.trip.planit.community.follow.dto;

import com.trip.planit.User.entity.User;

/** 팔로우 목록 응답: User 엔티티를 그대로 반환하면 password(해시)·email·fcmToken 이 노출되어 필요한 필드만 반환 */
public record FollowUserDto(Long userId, String nickname, String profile) {
    public static FollowUserDto from(User u) {
        return new FollowUserDto(u.getUserId(), u.getNickname(), u.getProfile());
    }
}
