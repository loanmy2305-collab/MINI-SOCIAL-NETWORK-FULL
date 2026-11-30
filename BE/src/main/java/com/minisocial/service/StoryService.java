package com.minisocial.service;

import com.minisocial.dto.request.CreateStoryRequest;
import com.minisocial.dto.request.ReplyStoryRequest;
import com.minisocial.dto.response.StoryReactionViewerResponse;
import com.minisocial.dto.response.StoryResponse;
import com.minisocial.dto.response.UserSummaryResponse;
import com.minisocial.entity.Friendship;
import com.minisocial.entity.Post;
import com.minisocial.entity.PostMedia;
import com.minisocial.entity.Story;
import com.minisocial.entity.StoryReaction;
import com.minisocial.entity.User;
import com.minisocial.exception.AppException;
import com.minisocial.repository.FriendshipRepository;
import com.minisocial.repository.FollowRepository;
import com.minisocial.repository.StoryReactionRepository;
import com.minisocial.repository.StoryRepository;
import com.minisocial.repository.StoryViewRepository;
import com.minisocial.repository.UserBlockRepository;
import com.minisocial.util.SecurityUtils;
import org.springframework.web.multipart.MultipartFile;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.io.IOException;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StoryService {

    private static final int STORY_LIFETIME_HOURS = 24;

    private final StoryRepository storyRepository;
    private final StoryViewRepository storyViewRepository;
    private final StoryReactionRepository storyReactionRepository;
    private final FriendshipRepository friendshipRepository;
    private final FollowRepository followRepository;
    private final UserBlockRepository userBlockRepository;
    private final SecurityUtils securityUtils;
    private final FileStorageService fileStorageService;
    private final DirectMessageService directMessageService;

    @Transactional
    public StoryResponse createStory(CreateStoryRequest request) {
        return saveStory(request, request.getMediaUrl(), request.getMediaType());
    }

    @Transactional
    public StoryResponse createStoryWithMedia(CreateStoryRequest request, MultipartFile file) throws IOException {
        if (file == null) {
            return saveStory(request, request.getMediaUrl(), request.getMediaType());
        }
        if (request.getMediaUrl() != null && !request.getMediaUrl().isBlank()) {
            throw new AppException(HttpStatus.BAD_REQUEST,
                    "Không thể gửi đồng thời file và media URL cho Story");
        }

        Story.MediaType detectedMediaType = fileStorageService.validatePostMediaFile(file) == PostMedia.MediaType.IMAGE
                ? Story.MediaType.IMAGE : Story.MediaType.VIDEO;
        if (request.getMediaType() != null && request.getMediaType() != detectedMediaType) {
            throw new AppException(HttpStatus.BAD_REQUEST,
                    "Loại media của Story không khớp với file đã tải lên");
        }
        String mediaUrl = detectedMediaType == Story.MediaType.IMAGE
                ? fileStorageService.uploadFile(file, "stories")
                : fileStorageService.uploadVideoFile(file, "stories");
        return saveStory(request, mediaUrl, detectedMediaType);
    }

    private StoryResponse saveStory(CreateStoryRequest request, String requestedMediaUrl,
                                    Story.MediaType requestedMediaType) {
        String content = request.getContent() == null || request.getContent().isBlank()
                ? null : request.getContent().trim();
        String mediaUrl = requestedMediaUrl == null || requestedMediaUrl.isBlank()
                ? null : requestedMediaUrl.trim();
        Story.MediaType mediaType = mediaUrl == null ? null
                : requestedMediaType == null ? Story.MediaType.IMAGE : requestedMediaType;
        if (content == null && mediaUrl == null) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Story phải có nội dung hoặc media");
        }
        if (mediaUrl == null && requestedMediaType != null) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Loại media chỉ hợp lệ khi có media URL");
        }

        LocalDateTime now = LocalDateTime.now();
        Story story = Story.builder()
                .author(securityUtils.getCurrentUser())
                .content(content)
                .mediaUrl(mediaUrl)
                .mediaType(mediaType)
                .visibility(request.getVisibility())
                .expiresAt(now.plusHours(STORY_LIFETIME_HOURS))
                .isDeleted(false)
                .build();
        storyRepository.save(story);
        return toResponse(story, 0, emptyReactionCounts(), null);
    }

    @Transactional(readOnly = true)
    public Page<StoryResponse> getActiveStories(Long authorId, Pageable pageable) {
        Long currentUserId = securityUtils.getCurrentUserId();
        Page<Story> stories = storyRepository.findVisibleToUser(authorId, currentUserId,
                Post.Visibility.PUBLIC, Post.Visibility.FRIENDS, Friendship.Status.ACCEPTED,
                LocalDateTime.now(), pageable);
        Collection<Long> storyIds = stories.getContent().stream().map(Story::getId).toList();
        Map<Long, Long> viewCounts = storyIds.isEmpty() ? Map.of()
                : storyViewRepository.findViewCounts(storyIds).stream()
                    .collect(Collectors.toMap(
                            StoryViewRepository.StoryViewCount::getStoryId,
                            StoryViewRepository.StoryViewCount::getViewCount));
        ReactionState reactions = reactionState(storyIds, currentUserId);
        return stories.map(story -> toResponse(story, viewCounts.getOrDefault(story.getId(), 0L),
                reactions.counts().getOrDefault(story.getId(), emptyReactionCounts()),
                reactions.current().get(story.getId())));
    }

    @Transactional
    public StoryResponse setReaction(Long storyId, StoryReaction.Type reactionType) {
        if (reactionType == null) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Cảm xúc không hợp lệ");
        }
        User currentUser = securityUtils.getCurrentUser();
        Story story = visibleStory(storyId, currentUser.getId());
        int inserted = storyReactionRepository.insertIfAbsent(storyId, currentUser.getId(),
                reactionType.name(), LocalDateTime.now());
        if (inserted == 0) {
            storyReactionRepository.updateReactionType(storyId, currentUser.getId(), reactionType.name());
        }
        return singleStoryResponse(story, currentUser.getId());
    }

    @Transactional
    public StoryResponse removeReaction(Long storyId) {
        User currentUser = securityUtils.getCurrentUser();
        Story story = visibleStory(storyId, currentUser.getId());
        storyReactionRepository.deleteByStoryIdAndUserId(storyId, currentUser.getId());
        return singleStoryResponse(story, currentUser.getId());
    }

    @Transactional
    public boolean recordView(Long storyId) {
        User viewer = securityUtils.getCurrentUser();
        Story story = storyRepository.findByIdAndIsDeletedFalse(storyId)
                .filter(item -> item.getExpiresAt().isAfter(LocalDateTime.now()))
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Story không tồn tại hoặc đã hết hạn"));
        ensureVisibleTo(story, viewer.getId());
        if (story.getAuthor().getId().equals(viewer.getId())) {
            return false;
        }
        return storyViewRepository.insertIfAbsent(storyId, viewer.getId(), LocalDateTime.now()) > 0;
    }

    @Transactional(readOnly = true)
    public Page<UserSummaryResponse> getStoryViewers(Long storyId, Pageable pageable) {
        Long currentUserId = securityUtils.getCurrentUserId();
        Story story = storyRepository.findByIdAndIsDeletedFalse(storyId)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Story không tồn tại"));
        if (!story.getAuthor().getId().equals(currentUserId)) {
            throw new AppException(HttpStatus.FORBIDDEN, "Chỉ chủ Story mới được xem danh sách lượt xem");
        }
        return storyViewRepository.findViewers(storyId, pageable)
                .map(StoryService::toUserSummary);
    }

    @Transactional(readOnly = true)
    public List<StoryReactionViewerResponse> getReactionViewers(Long storyId) {
        Long currentUserId = securityUtils.getCurrentUserId();
        Story story = storyRepository.findByIdAndIsDeletedFalse(storyId)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Story không tồn tại"));
        if (!story.getAuthor().getId().equals(currentUserId)) {
            throw new AppException(HttpStatus.FORBIDDEN, "Chỉ chủ Story mới xem được danh sách cảm xúc");
        }
        return storyReactionRepository.findActiveByStoryId(storyId).stream()
                .map(reaction -> StoryReactionViewerResponse.builder()
                        .user(toUserSummary(reaction.getUser()))
                        .reactionType(reaction.getReactionType().name())
                        .build())
                .toList();
    }

    @Transactional
    public void replyToStory(Long storyId, ReplyStoryRequest request) {
        User currentUser = securityUtils.getCurrentUser();
        Story story = visibleStory(storyId, currentUser.getId());
        if (story.getAuthor().getId().equals(currentUser.getId())) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Không thể trả lời tin của chính mình");
        }
        directMessageService.sendStoryReply(story.getAuthor().getId(), request.getContent().trim(), story);
    }

    @Transactional
    public void deleteStory(Long storyId) {
        User currentUser = securityUtils.getCurrentUser();
        Story story = storyRepository.findByIdAndIsDeletedFalse(storyId)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Story không tồn tại"));
        if (!story.getAuthor().getId().equals(currentUser.getId()) && currentUser.getRole() != User.Role.ADMIN) {
            throw new AppException(HttpStatus.FORBIDDEN, "Bạn không có quyền xóa Story này");
        }
        story.setIsDeleted(true);
    }

    private void ensureVisibleTo(Story story, Long userId) {
        Long authorId = story.getAuthor().getId();
        if (!Boolean.TRUE.equals(story.getAuthor().getIsActive())
                || !Boolean.TRUE.equals(story.getAuthor().getIsEmailVerified())
                || (userBlockRepository.existsByBlockerIdAndBlockedId(userId, authorId)
                    || userBlockRepository.existsByBlockerIdAndBlockedId(authorId, userId))) {
            throw new AppException(HttpStatus.NOT_FOUND, "Story không tồn tại");
        }
        if (authorId.equals(userId)) {
            return;
        }
        if (Boolean.TRUE.equals(story.getAuthor().getIsPrivate())
                && !followRepository.hasAcceptedFollow(userId, authorId)) {
            throw new AppException(HttpStatus.NOT_FOUND, "Story không tồn tại");
        }
        boolean visible = switch (story.getVisibility()) {
            case PUBLIC -> true;
            case FRIENDS -> friendshipRepository.existsFriendshipBetween(
                    userId, authorId, Friendship.Status.ACCEPTED);
            case PRIVATE -> false;
        };
        if (!visible) {
            throw new AppException(HttpStatus.NOT_FOUND, "Story không tồn tại");
        }
    }

    private Story visibleStory(Long storyId, Long userId) {
        Story story = storyRepository.findByIdAndIsDeletedFalse(storyId)
                .filter(item -> item.getExpiresAt().isAfter(LocalDateTime.now()))
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Story không tồn tại hoặc đã hết hạn"));
        ensureVisibleTo(story, userId);
        return story;
    }

    private StoryResponse singleStoryResponse(Story story, Long currentUserId) {
        long viewCount = storyViewRepository.findViewCounts(List.of(story.getId())).stream()
                .map(StoryViewRepository.StoryViewCount::getViewCount)
                .findFirst()
                .orElse(0L);
        ReactionState reactions = reactionState(List.of(story.getId()), currentUserId);
        return toResponse(story, viewCount,
                reactions.counts().getOrDefault(story.getId(), emptyReactionCounts()),
                reactions.current().get(story.getId()));
    }

    private ReactionState reactionState(Collection<Long> storyIds, Long currentUserId) {
        Map<Long, Map<String, Long>> counts = new HashMap<>();
        Map<Long, String> current = new HashMap<>();
        if (storyIds == null || storyIds.isEmpty()) {
            return new ReactionState(counts, current);
        }
        storyReactionRepository.findCountsByStoryIds(storyIds).forEach(row -> {
            Map<String, Long> storyCounts = counts.computeIfAbsent(row.getStoryId(), ignored -> emptyReactionCounts());
            storyCounts.put(row.getReactionType().name(), row.getReactionCount());
        });
        storyReactionRepository.findByStoryIdInAndUserId(storyIds, currentUserId)
                .forEach(reaction -> current.put(reaction.getStory().getId(), reaction.getReactionType().name()));
        return new ReactionState(counts, current);
    }

    private Map<String, Long> emptyReactionCounts() {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (StoryReaction.Type type : StoryReaction.Type.values()) {
            counts.put(type.name(), 0L);
        }
        return counts;
    }

    private StoryResponse toResponse(Story story, long viewCount, Map<String, Long> reactionCounts,
                                     String currentUserReaction) {
        return StoryResponse.builder()
                .id(story.getId())
                .author(toUserSummary(story.getAuthor()))
                .content(story.getContent())
                .mediaUrl(story.getMediaUrl())
                .mediaType(story.getMediaType())
                .visibility(story.getVisibility())
                .expiresAt(story.getExpiresAt())
                .viewCount(viewCount)
                .reactionCounts(reactionCounts == null ? emptyReactionCounts() : reactionCounts)
                .currentUserReaction(currentUserReaction)
                .createdAt(story.getCreatedAt())
                .build();
    }

    private record ReactionState(Map<Long, Map<String, Long>> counts, Map<Long, String> current) {
    }

    private static UserSummaryResponse toUserSummary(User user) {
        return UserSummaryResponse.builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .username(user.getUsername())
                .avatarUrl(user.getAvatarUrl())
                .build();
    }
}
