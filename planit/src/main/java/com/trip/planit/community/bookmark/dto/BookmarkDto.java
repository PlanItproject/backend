package com.trip.planit.community.bookmark.dto;

import com.trip.planit.community.bookmark.entity.SavedPost;

/** 북마크 응답. 기존: SavedPost 엔티티를 그대로 반환해 User(비밀번호 해시, 이메일, FCM 토큰)까지 노출 */
public record BookmarkDto(Long id, boolean matePost, String postCategory, Long matePostId) {
    public static BookmarkDto from(SavedPost s) {
        return new BookmarkDto(s.getId(), s.getMatePost() != null, // Lombok 이 isMatePost 게터를 matePost 와 충돌로 생성하지 않음
               
                s.getPost() != null ? s.getPost().name() : null,
                s.getMatePost() != null ? s.getMatePost().getId() : null);
    }
}
