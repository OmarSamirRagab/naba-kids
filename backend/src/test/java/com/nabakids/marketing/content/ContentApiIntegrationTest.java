package com.nabakids.marketing.content;

import com.nabakids.marketing.support.EmbeddedPostgresIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Full-stack test: real HTTP server + Spring context + Flyway + real PostgreSQL 16.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ContentApiIntegrationTest extends EmbeddedPostgresIntegrationTest {

    private static final String BASE = "/api/v1/content/posts";

    @Autowired TestRestTemplate http;
    @Autowired JdbcTemplate jdbc;

    private UUID createDraft(String title) {
        ResponseEntity<Map> res = http.postForEntity(BASE,
                Map.of("title", title, "body", "مع Naba Kids يتعلم طفلك ويكتشف مهارات جديدة."), Map.class);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return UUID.fromString((String) res.getBody().get("id"));
    }

    private ResponseEntity<Map> postJson(String path, Object body) {
        return http.postForEntity(BASE + path, body, Map.class);
    }

    private int approvalEventCount(UUID postId, String decision) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM approval_events WHERE post_id = ? AND decision = ?",
                Integer.class, postId, decision);
    }

    @Test
    void healthEndpointIsUp() {
        ResponseEntity<Map> res = http.getForEntity("/actuator/health", Map.class);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(res.getBody()).containsEntry("status", "UP");
    }

    @Test
    void flywayAppliedAllMigrations() {
        List<String> versions = jdbc.queryForList(
                "SELECT version FROM flyway_schema_history WHERE success ORDER BY installed_rank", String.class);
        assertThat(versions).containsExactly("1", "2");
    }

    @Test
    void approvalWorkflowEndToEnd() {
        UUID id = createDraft("رحلة تعلم ممتعة");

        ResponseEntity<Map> submitted = postJson("/" + id + "/submit", null);
        assertThat(submitted.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(submitted.getBody()).containsEntry("status", "PENDING_APPROVAL");

        ResponseEntity<List<Map<String, Object>>> pending = http.exchange(BASE + "?status=PENDING_APPROVAL",
                HttpMethod.GET, null, new ParameterizedTypeReference<>() {});
        assertThat(pending.getBody()).extracting(m -> m.get("id")).contains(id.toString());

        ResponseEntity<Map> approved = postJson("/" + id + "/approve", Map.of("actor", "owner", "note", "تمت المراجعة"));
        assertThat(approved.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(approved.getBody()).containsEntry("status", "APPROVED");
        assertThat(approvalEventCount(id, "APPROVED")).isEqualTo(1);

        // Approval never publishes in Phase 1
        assertThat(jdbc.queryForObject("SELECT published_at IS NULL FROM content_posts WHERE id = ?", Boolean.class, id))
                .isTrue();
    }

    @Test
    void duplicateApprovalIsRejectedAndAuditedOnce() {
        UUID id = createDraft("منشور للموافقة المكررة");
        postJson("/" + id + "/submit", null);
        assertThat(postJson("/" + id + "/approve", Map.of("actor", "owner")).getStatusCode()).isEqualTo(HttpStatus.OK);

        ResponseEntity<Map> second = postJson("/" + id + "/approve", Map.of("actor", "owner"));
        assertThat(second.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(approvalEventCount(id, "APPROVED")).isEqualTo(1);
    }

    @Test
    void concurrentApprovalsProduceExactlyOneApproval() throws Exception {
        UUID id = createDraft("منشور للموافقة المتزامنة");
        postJson("/" + id + "/submit", null);

        int threads = 5;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<HttpStatus>> results = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            results.add(pool.submit(() -> {
                start.await();
                return HttpStatus.valueOf(postJson("/" + id + "/approve", Map.of("actor", "owner"))
                        .getStatusCode().value());
            }));
        }
        start.countDown();
        List<HttpStatus> statuses = new ArrayList<>();
        for (Future<HttpStatus> f : results) statuses.add(f.get(30, TimeUnit.SECONDS));
        pool.shutdown();

        assertThat(statuses).filteredOn(s -> s == HttpStatus.OK).hasSize(1);
        assertThat(statuses).filteredOn(s -> s == HttpStatus.CONFLICT).hasSize(threads - 1);
        assertThat(approvalEventCount(id, "APPROVED")).isEqualTo(1);
    }

    @Test
    void rejectThenResubmitThenApprove() {
        UUID id = createDraft("منشور يحتاج تعديل");
        postJson("/" + id + "/submit", null);

        ResponseEntity<Map> rejected = postJson("/" + id + "/reject",
                Map.of("actor", "owner", "note", "عدّل النص وأضف دعوة واضحة للتسجيل"));
        assertThat(rejected.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(rejected.getBody()).containsEntry("status", "REJECTED")
                .containsEntry("rejectionReason", "عدّل النص وأضف دعوة واضحة للتسجيل");

        assertThat(postJson("/" + id + "/submit", null).getBody()).containsEntry("status", "PENDING_APPROVAL");
        assertThat(postJson("/" + id + "/approve", Map.of("actor", "owner")).getBody()).containsEntry("status", "APPROVED");
        assertThat(approvalEventCount(id, "REJECTED")).isEqualTo(1);
        assertThat(approvalEventCount(id, "APPROVED")).isEqualTo(1);
    }

    @Test
    void draftCannotBeApprovedDirectly() {
        UUID id = createDraft("مسودة");
        ResponseEntity<Map> res = postJson("/" + id + "/approve", Map.of("actor", "owner"));
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(approvalEventCount(id, "APPROVED")).isZero();
    }

    @Test
    void unknownPostReturns404() {
        ResponseEntity<Map> res = postJson("/" + UUID.randomUUID() + "/submit", null);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(res.getBody()).containsEntry("error", "Post not found");
    }

    @Test
    void databaseEnforcesArabicOnlyLanguage() {
        UUID id = UUID.randomUUID();
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> jdbc.update(
                "INSERT INTO content_posts (id, title, body, language) VALUES (?, 't', 'b', 'en')", id))
                .hasMessageContaining("chk_content_posts_language");
    }
}
