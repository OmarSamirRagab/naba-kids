CREATE TABLE content_posts (
    id UUID PRIMARY KEY,
    title VARCHAR(180) NOT NULL,
    body TEXT NOT NULL,
    language VARCHAR(10) NOT NULL DEFAULT 'ar',
    platform VARCHAR(30) NOT NULL DEFAULT 'FACEBOOK',
    status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    scheduled_at TIMESTAMPTZ NULL,
    published_at TIMESTAMPTZ NULL,
    rejection_reason VARCHAR(500) NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_content_posts_status CHECK (status IN ('DRAFT','PENDING_APPROVAL','APPROVED','REJECTED','SCHEDULED','PUBLISHED','FAILED')),
    CONSTRAINT chk_content_posts_language CHECK (language = 'ar')
);
CREATE INDEX idx_content_posts_status_created ON content_posts(status, created_at DESC);

CREATE TABLE approval_events (
    id UUID PRIMARY KEY,
    post_id UUID NOT NULL REFERENCES content_posts(id) ON DELETE CASCADE,
    decision VARCHAR(20) NOT NULL,
    actor VARCHAR(120) NOT NULL,
    note VARCHAR(500) NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_approval_decision CHECK (decision IN ('APPROVED','REJECTED'))
);
CREATE INDEX idx_approval_events_post_created ON approval_events(post_id, created_at DESC);
