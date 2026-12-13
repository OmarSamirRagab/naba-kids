package com.nabakids.marketing.content;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface ContentPostRepository extends JpaRepository<ContentPost, UUID> {
    List<ContentPost> findAllByOrderByCreatedAtDesc();
    List<ContentPost> findByStatusOrderByCreatedAtDesc(PostStatus status);
}
