-- Optimistic locking: prevents two concurrent approval/rejection decisions on the same post.
ALTER TABLE content_posts ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
