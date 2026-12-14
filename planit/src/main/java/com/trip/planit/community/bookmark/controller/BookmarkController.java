package com.trip.planit.community.bookmark.controller;

import com.trip.planit.community.bookmark.dto.BookmarkDto;
import com.trip.planit.community.bookmark.service.BookmarkService;
import com.trip.planit.global.auth.AuthUser;
import com.trip.planit.global.auth.LoginUser;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@CrossOrigin(origins = "http://localhost:5173", allowCredentials = "true")
@RestController
@RequestMapping("/bookmark")
@RequiredArgsConstructor
public class BookmarkController {

    private final BookmarkService bookmarkService;

    // 내 북마크 조회. 기존 호환용 username(userId) 파라미터가 본인과 다르면 403
    @GetMapping
    public List<BookmarkDto> getBookmarks(@RequestParam(required = false) String username, @LoginUser AuthUser user) {
        if (username != null) {
            Long requested;
            try {
                requested = Long.valueOf(username);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("유효하지 않은 유저 ID입니다.");
            }
            user.checkOwner(requested);
        }
        return bookmarkService.getSavedPosts(user.id());
    }

    // 북마크 삭제: 본인 것만 (아니면 403)
    @DeleteMapping("/{savedPostId}")
    public String removeBookmark(@PathVariable Long savedPostId, @LoginUser AuthUser user) {
        return bookmarkService.removeBookmark(savedPostId, user);
    }
}
