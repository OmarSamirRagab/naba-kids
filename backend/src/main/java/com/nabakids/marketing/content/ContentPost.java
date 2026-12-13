package com.nabakids.marketing.content;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "content_posts")
public class ContentPost {
    @Id
    private UUID id;
    @Column(nullable = false, length = 180)
    private String title;
    @Column(nullable = false, columnDefinition = "text")
    private String body;
    @Column(nullable = false, length = 10)
    private String language = "ar";
    @Column(nullable = false, length = 30)
    private String platform = "FACEBOOK";
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PostStatus status = PostStatus.DRAFT;
    private OffsetDateTime scheduledAt;
    private OffsetDateTime publishedAt;
    @Column(length = 500)
    private String rejectionReason;
    @Column(nullable = false)
    private OffsetDateTime createdAt;
    @Column(nullable = false)
    private OffsetDateTime updatedAt;
    @Version
    @Column(nullable = false)
    private long version;

    protected ContentPost() {}

    public ContentPost(String title, String body) {
        this.id = UUID.randomUUID();
        this.title = title;
        this.body = body;
        this.language = "ar";
        this.platform = "FACEBOOK";
        this.status = PostStatus.DRAFT;
        this.createdAt = OffsetDateTime.now();
        this.updatedAt = this.createdAt;
    }

    public void submitForApproval() {
        if (status != PostStatus.DRAFT && status != PostStatus.REJECTED)
            throw new IllegalStateException("Only draft or rejected posts can be submitted for approval");
        status = PostStatus.PENDING_APPROVAL;
        rejectionReason = null;
        updatedAt = OffsetDateTime.now();
    }

    public void approve() {
        if (status != PostStatus.PENDING_APPROVAL)
            throw new IllegalStateException("Only posts awaiting approval can be approved");
        status = PostStatus.APPROVED;
        updatedAt = OffsetDateTime.now();
    }

    public void reject(String reason) {
        if (status != PostStatus.PENDING_APPROVAL)
            throw new IllegalStateException("Only posts awaiting approval can be rejected");
        status = PostStatus.REJECTED;
        rejectionReason = reason;
        updatedAt = OffsetDateTime.now();
    }

    public UUID getId() { return id; }
    public String getTitle() { return title; }
    public String getBody() { return body; }
    public String getLanguage() { return language; }
    public String getPlatform() { return platform; }
    public PostStatus getStatus() { return status; }
    public OffsetDateTime getScheduledAt() { return scheduledAt; }
    public OffsetDateTime getPublishedAt() { return publishedAt; }
    public String getRejectionReason() { return rejectionReason; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
}
