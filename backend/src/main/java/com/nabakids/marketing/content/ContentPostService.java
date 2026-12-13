package com.nabakids.marketing.content;

import com.nabakids.marketing.content.ContentDtos.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.UUID;

@Service
public class ContentPostService {
    private final ContentPostRepository posts;
    private final ApprovalEventRepository events;

    public ContentPostService(ContentPostRepository posts, ApprovalEventRepository events) {
        this.posts = posts; this.events = events;
    }

    @Transactional
    public PostResponse create(CreatePostRequest request) {
        return PostResponse.from(posts.save(new ContentPost(request.title().trim(), request.body().trim())));
    }

    @Transactional(readOnly = true)
    public List<PostResponse> list(PostStatus status) {
        List<ContentPost> result = status == null ? posts.findAllByOrderByCreatedAtDesc()
                : posts.findByStatusOrderByCreatedAtDesc(status);
        return result.stream().map(PostResponse::from).toList();
    }

    @Transactional
    public PostResponse submit(UUID id) {
        ContentPost post = get(id); post.submitForApproval();
        return PostResponse.from(post);
    }

    @Transactional
    public PostResponse approve(UUID id, DecisionRequest request) {
        ContentPost post = get(id); post.approve();
        events.save(new ApprovalEvent(id, "APPROVED", request.actor(), request.note()));
        return PostResponse.from(post);
    }

    @Transactional
    public PostResponse reject(UUID id, DecisionRequest request) {
        ContentPost post = get(id);
        String reason = request.note() == null || request.note().isBlank() ? "Rejected by reviewer" : request.note();
        post.reject(reason);
        events.save(new ApprovalEvent(id, "REJECTED", request.actor(), request.note()));
        return PostResponse.from(post);
    }

    private ContentPost get(UUID id) {
        return posts.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Post not found"));
    }
}
