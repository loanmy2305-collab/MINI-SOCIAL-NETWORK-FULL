package com.minisocial.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class MessageStoryPreviewResponse {
    private Long id;
    private String authorName;
    private String content;
    private String mediaUrl;
    private String mediaType;
    private LocalDateTime expiresAt;
}
