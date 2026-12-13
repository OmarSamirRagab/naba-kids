package com.nabakids.marketing.content;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.util.UUID;

public final class ContentDtos {
    private ContentDtos() {}
    public record CreatePostRequest(@NotBlank @Size(max = 180) String title,
                                    @NotBlank @Size(max = 10000) String body) {}
    public record DecisionRequest(@NotBlank @Size(max = 120) String actor,
                                  @Size(max = 500) String note) {}
    public record PostResponse(UUID id, String title, String body, String language,
                               String platform, PostStatus status, String rejectionReason,
                               OffsetDateTime createdAt, OffsetDateTime updatedAt) {
        static PostResponse from(ContentPost p) {
            return new PostResponse(p.getId(), p.getTitle(), p.getBody(), p.getLanguage(),
                    p.getPlatform(), p.getStatus(), p.getRejectionReason(), p.getCreatedAt(), p.getUpdatedAt());
        }
    }
}
