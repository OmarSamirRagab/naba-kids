package com.nabakids.marketing.content;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "approval_events")
public class ApprovalEvent {
    @Id private UUID id;
    @Column(name = "post_id", nullable = false) private UUID postId;
    @Column(nullable = false, length = 20) private String decision;
    @Column(nullable = false, length = 120) private String actor;
    @Column(length = 500) private String note;
    @Column(nullable = false) private OffsetDateTime createdAt;

    protected ApprovalEvent() {}
    public ApprovalEvent(UUID postId, String decision, String actor, String note) {
        this.id = UUID.randomUUID(); this.postId = postId; this.decision = decision;
        this.actor = actor; this.note = note; this.createdAt = OffsetDateTime.now();
    }
}
