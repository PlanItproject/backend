package com.trip.planit.community.bookmark.repository;

import com.trip.planit.User.entity.User;
import com.trip.planit.community.bookmark.entity.SavedPost;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SavedPostRepository extends JpaRepository<SavedPost, Long> {
    List<SavedPost> findAllByUser(User user);

    List<SavedPost> findAllByUser_UserId(Long userId);
}
