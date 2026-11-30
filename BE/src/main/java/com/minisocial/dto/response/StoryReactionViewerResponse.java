package com.minisocial.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class StoryReactionViewerResponse {
    private UserSummaryResponse user;
    private String reactionType;
}
