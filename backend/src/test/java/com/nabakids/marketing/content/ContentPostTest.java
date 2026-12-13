package com.nabakids.marketing.content;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ContentPostTest {

    private ContentPost newPost() {
        return new ContentPost("عنوان", "نص المنشور");
    }

    @Test
    void newPostIsArabicFacebookDraft() {
        ContentPost post = newPost();
        assertThat(post.getId()).isNotNull();
        assertThat(post.getStatus()).isEqualTo(PostStatus.DRAFT);
        assertThat(post.getLanguage()).isEqualTo("ar");
        assertThat(post.getPlatform()).isEqualTo("FACEBOOK");
        assertThat(post.getPublishedAt()).isNull();
    }

    @Test
    void draftCanBeSubmittedThenApproved() {
        ContentPost post = newPost();
        post.submitForApproval();
        assertThat(post.getStatus()).isEqualTo(PostStatus.PENDING_APPROVAL);
        post.approve();
        assertThat(post.getStatus()).isEqualTo(PostStatus.APPROVED);
    }

    @Test
    void rejectedPostKeepsReasonAndCanBeResubmitted() {
        ContentPost post = newPost();
        post.submitForApproval();
        post.reject("أضف دعوة للتسجيل");
        assertThat(post.getStatus()).isEqualTo(PostStatus.REJECTED);
        assertThat(post.getRejectionReason()).isEqualTo("أضف دعوة للتسجيل");

        post.submitForApproval();
        assertThat(post.getStatus()).isEqualTo(PostStatus.PENDING_APPROVAL);
        assertThat(post.getRejectionReason()).isNull();
    }

    @Test
    void draftCannotBeApprovedWithoutSubmission() {
        ContentPost post = newPost();
        assertThatThrownBy(post::approve).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> post.reject("x")).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void approvedPostCannotBeApprovedRejectedOrResubmittedAgain() {
        ContentPost post = newPost();
        post.submitForApproval();
        post.approve();
        assertThatThrownBy(post::approve).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> post.reject("x")).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(post::submitForApproval).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void pendingPostCannotBeSubmittedTwice() {
        ContentPost post = newPost();
        post.submitForApproval();
        assertThatThrownBy(post::submitForApproval).isInstanceOf(IllegalStateException.class);
    }
}
