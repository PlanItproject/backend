package com.trip.planit.community.post.repository;

import com.trip.planit.User.entity.User;
import com.trip.planit.community.post.entity.Post;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PostRepository extends JpaRepository<Post, Long> {
    List<Post> findByCategory(String category);

    List<Post> findByAuthorInOrderByCreatedAtDesc(List<User> followings);

    /** 작성자를 fetch join 으로 함께 조회 (이미지는 default_batch_fetch_size 로 IN 배치 조회) */
    @Query("select p from Post p left join fetch p.author order by p.createdAt desc, p.id desc")
    List<Post> findAllWithAuthor();

    /** 페이지 단위 조회: 작성자 fetch join + count 쿼리 분리 */
    @EntityGraph(attributePaths = "author")
    @Query(value = "select p from Post p order by p.createdAt desc, p.id desc",
           countQuery = "select count(p) from Post p")
    Page<Post> findPageWithAuthor(Pageable pageable);

    @Query("select p from Post p left join fetch p.author where p.id = :id")
    Optional<Post> findByIdWithAuthor(@Param("id") Long id);

    /** 팔로우한 사용자들의 게시글: 팔로잉 목록 조회 + IN 조회를 서브쿼리 1회로 합침 */
    @Query("""
            select p from Post p join fetch p.author a
             where a.userId in (select f.following.userId from Follow f where f.follower.userId = :userId)
             order by p.createdAt desc, p.id desc
            """)
    List<Post> findFollowedFeed(@Param("userId") Long userId);
}
