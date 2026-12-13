package com.nabakids.marketing.content;

import com.nabakids.marketing.content.ContentDtos.CreatePostRequest;
import com.nabakids.marketing.content.ContentDtos.DecisionRequest;
import com.nabakids.marketing.content.ContentDtos.PostResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ContentPostServiceTest {

    @Mock ContentPostRepository posts;
    @Mock ApprovalEventRepository events;
    ContentPostService service;

    @BeforeEach
    void setUp() {
        service = new ContentPostService(posts, events);
    }

    private ContentPost pendingPost() {
        ContentPost post = new ContentPost("عنوان", "نص");
        post.submitForApproval();
        when(posts.findById(post.getId())).thenReturn(Optional.of(post));
        return post;
    }

    @Test
    void createTrimsInputAndSavesDraft() {
        when(posts.save(any(ContentPost.class))).thenAnswer(inv -> inv.getArgument(0));
        PostResponse response = service.create(new CreatePostRequest("  عنوان  ", "  نص  "));
        assertThat(response.title()).isEqualTo("عنوان");
        assertThat(response.body()).isEqualTo("نص");
        assertThat(response.status()).isEqualTo(PostStatus.DRAFT);
    }

    @Test
    void approveRecordsAuditEvent() {
        ContentPost post = pendingPost();
        PostResponse response = service.approve(post.getId(), new DecisionRequest("owner", "تمت المراجعة"));

        assertThat(response.status()).isEqualTo(PostStatus.APPROVED);
        verify(events).save(any(ApprovalEvent.class));
    }

    @Test
    void rejectWithoutNoteUsesDefaultReason() {
        ContentPost post = pendingPost();
        PostResponse response = service.reject(post.getId(), new DecisionRequest("owner", "  "));

        assertThat(response.status()).isEqualTo(PostStatus.REJECTED);
        assertThat(response.rejectionReason()).isEqualTo("Rejected by reviewer");
        verify(events).save(any(ApprovalEvent.class));
    }

    @Test
    void failedTransitionDoesNotRecordAuditEvent() {
        ContentPost post = new ContentPost("عنوان", "نص"); // still DRAFT
        when(posts.findById(post.getId())).thenReturn(Optional.of(post));

        assertThatThrownBy(() -> service.approve(post.getId(), new DecisionRequest("owner", null)))
                .isInstanceOf(IllegalStateException.class);
        verifyNoInteractions(events);
    }

    @Test
    void unknownPostReturnsNotFound() {
        UUID id = UUID.randomUUID();
        when(posts.findById(id)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.submit(id))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Post not found");
    }

    @Test
    void listFiltersByStatusWhenProvided() {
        service.list(PostStatus.PENDING_APPROVAL);
        verify(posts).findByStatusOrderByCreatedAtDesc(PostStatus.PENDING_APPROVAL);
        verify(posts, never()).findAllByOrderByCreatedAtDesc();

        service.list(null);
        verify(posts).findAllByOrderByCreatedAtDesc();
    }
}
