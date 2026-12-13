package com.nabakids.marketing.content;

import com.nabakids.marketing.content.ContentDtos.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/content/posts")
public class ContentPostController {
    private final ContentPostService service;
    public ContentPostController(ContentPostService service) { this.service = service; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PostResponse create(@Valid @RequestBody CreatePostRequest request) { return service.create(request); }

    @GetMapping
    public List<PostResponse> list(@RequestParam(required = false) PostStatus status) { return service.list(status); }

    @PostMapping("/{id}/submit")
    public PostResponse submit(@PathVariable UUID id) { return service.submit(id); }

    @PostMapping("/{id}/approve")
    public PostResponse approve(@PathVariable UUID id, @Valid @RequestBody DecisionRequest request) { return service.approve(id, request); }

    @PostMapping("/{id}/reject")
    public PostResponse reject(@PathVariable UUID id, @Valid @RequestBody DecisionRequest request) { return service.reject(id, request); }
}
