package com.trip.planit.community.bookmark.service;

import com.trip.planit.community.bookmark.dto.BookmarkDto;
import com.trip.planit.community.bookmark.entity.SavedPost;
import com.trip.planit.community.bookmark.repository.SavedPostRepository;
import com.trip.planit.global.auth.AuthUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BookmarkService {

    private final SavedPostRepository savedPostRepository;

    public List<BookmarkDto> getSavedPosts(Long userId) {
        return savedPostRepository.findAllByUser_UserId(userId).stream().map(BookmarkDto::from).toList();
    }

    @Transactional
    public String removeBookmark(Long savedPostId, AuthUser user) {
        SavedPost saved = savedPostRepository.findById(savedPostId)
                .orElseThrow(() -> new IllegalArgumentException("북마크를 찾을 수 없습니다."));
        user.checkOwner(saved.getUser().getUserId());
        savedPostRepository.delete(saved);
        return "북마크가 삭제되었습니다.";
    }
}
