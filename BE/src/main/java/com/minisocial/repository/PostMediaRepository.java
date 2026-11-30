package com.minisocial.repository;

import com.minisocial.entity.PostMedia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PostMediaRepository extends JpaRepository<PostMedia, Long> {

    List<PostMedia> findByPostIdOrderByPositionAscIdAsc(Long postId);

    boolean existsByPostId(Long postId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from PostMedia media where media.post.id = :postId")
    void deleteByPostId(@Param("postId") Long postId);
}
