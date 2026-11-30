package com.minisocial.repository;

import com.minisocial.entity.StoryReaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface StoryReactionRepository extends JpaRepository<StoryReaction, Long> {

    List<StoryReaction> findByStoryIdInAndUserId(Collection<Long> storyIds, Long userId);

    @Modifying
    @Query(value = "INSERT IGNORE INTO story_reactions (story_id, user_id, reaction_type, created_at) " +
            "VALUES (:storyId, :userId, :reactionType, :createdAt)", nativeQuery = true)
    int insertIfAbsent(@Param("storyId") Long storyId,
                       @Param("userId") Long userId,
                       @Param("reactionType") String reactionType,
                       @Param("createdAt") LocalDateTime createdAt);

    @Modifying
    @Query(value = "UPDATE story_reactions SET reaction_type = :reactionType " +
            "WHERE story_id = :storyId AND user_id = :userId", nativeQuery = true)
    int updateReactionType(@Param("storyId") Long storyId,
                           @Param("userId") Long userId,
                           @Param("reactionType") String reactionType);

    long deleteByStoryIdAndUserId(Long storyId, Long userId);

    @Query("SELECT reaction FROM StoryReaction reaction JOIN FETCH reaction.user user "
            + "WHERE reaction.story.id = :storyId AND user.isActive = true AND user.isEmailVerified = true "
            + "ORDER BY reaction.createdAt DESC")
    List<StoryReaction> findActiveByStoryId(@Param("storyId") Long storyId);

    @Query("SELECT reaction.story.id AS storyId, reaction.reactionType AS reactionType, COUNT(reaction.id) AS reactionCount " +
            "FROM StoryReaction reaction WHERE reaction.story.id IN :storyIds " +
            "GROUP BY reaction.story.id, reaction.reactionType")
    List<ReactionCountProjection> findCountsByStoryIds(@Param("storyIds") Collection<Long> storyIds);

    interface ReactionCountProjection {
        Long getStoryId();
        StoryReaction.Type getReactionType();
        Long getReactionCount();
    }
}
