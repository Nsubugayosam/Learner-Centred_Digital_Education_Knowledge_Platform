package com.nilechainlabs.knowledge.library.controller;

import com.nilechainlabs.knowledge.library.service.ResourceContentService;
import java.util.Map;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Authenticated proxy for approved object-backed reader content. */
@RestController
@RequestMapping("/api/v1/library/resources/{resourceId}")
public class ResourceContentController {
  private final ResourceContentService content;

  public ResourceContentController(ResourceContentService content) {
    this.content = content;
  }

  @GetMapping("/file")
  public Map<String, Object> metadata(@PathVariable UUID resourceId) {
    return content.metadata(resourceId);
  }

  @GetMapping("/content")
  public Map<String, Object> content(@PathVariable UUID resourceId) {
    return content.content(resourceId);
  }
}
