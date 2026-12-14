package com.trip.planit.community.post.repository;

import com.trip.planit.User.entity.User;
import com.trip.planit.community.post.entity.Post;
import com.trip.planit.community.post.entity.PostComment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PostCommentRepository extends JpaRepository<PostComment, Long> {

    List<PostComment> findByPost(Post post);

    /** 댓글 + 작성자를 한 번에 조회 (작성자 N+1 제거) */
    @Query("select c from PostComment c join fetch c.author where c.post.id = :postId order by c.createdAt, c.id")
    List<PostComment> findByPostIdWithAuthor(@Param("postId") Long postId);

    @Query("select c from PostComment c join fetch c.author join fetch c.post p left join fetch p.author where c.id = :id")
    Optional<PostComment> findByIdWithAuthorAndPost(@Param("id") Long id);
}
