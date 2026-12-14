package com.trip.planit.community.mate.repository;

import com.trip.planit.community.mate.entity.MatePost;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MateRepository extends JpaRepository<MatePost, Long> {

    @Query("select m from MatePost m left join fetch m.author order by m.id desc")
    List<MatePost> findAllWithAuthor();

    @EntityGraph(attributePaths = "author")
    @Query(value = "select m from MatePost m order by m.id desc", countQuery = "select count(m) from MatePost m")
    Page<MatePost> findPageWithAuthor(Pageable pageable);

    @Query("select m from MatePost m left join fetch m.author where m.id = :id")
    Optional<MatePost> findByIdWithAuthor(@Param("id") Long id);
}
