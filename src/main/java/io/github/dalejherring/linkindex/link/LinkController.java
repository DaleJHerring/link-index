package io.github.dalejherring.linkindex.link;

import io.github.dalejherring.linkindex.security.Owner;
import io.github.dalejherring.linkindex.video.OEmbedClient;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.Map;

/**
 * Links API. Visitors may list approved links, suggest a link and count a click.
 * Everything else is owner-only; SecurityConfig enforces that before a request gets here.
 */
@RestController
@RequestMapping("/api")
public class LinkController {

    private final LinkService service;
    private final OEmbedClient oembed;

    public LinkController(LinkService service, OEmbedClient oembed) {
        this.service = service;
        this.oembed = oembed;
    }

    @GetMapping("/links")
    public LinkPage list(@RequestParam(required = false) String q,
                         @RequestParam(required = false) String tag,
                         @RequestParam(required = false) String collection,
                         @RequestParam(required = false) String status,
                         @RequestParam(required = false) String sort) {
        return service.list(q, tag, collection, status, sort);
    }

    @PostMapping("/links")
    public ResponseEntity<Link> create(@Valid @RequestBody LinkRequest req, Authentication auth) {
        // ask YouTube or Vimeo first, outside the database transaction
        Link l = service.create(req, Owner.is(auth), oembed.lookup(VideoUrl.parse(req.url())));
        return ResponseEntity.created(URI.create("/api/links/" + l.getId())).body(l);
    }

    @PatchMapping("/links/{id}")
    public Link update(@PathVariable String id, @Valid @RequestBody LinkRequest req) {
        return service.update(id, req);
    }

    /**
     * Owner-only: asks YouTube or Vimeo who uploaded the video, saves that channel and marks it checked.
     * Answers {"link": Link, "found": {"title", "author", "authorUrl"}}, or 502 lookup_failed.
     */
    @PostMapping("/links/{id}/check")
    public LinkService.CheckResult check(@PathVariable String id) {
        // ask YouTube or Vimeo outside the database transaction, as create does
        Link l = service.get(id);
        return service.check(id, oembed.lookup(VideoUrl.parse(l.getUrl())));
    }

    @DeleteMapping("/links/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        service.delete(id);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }

    @PostMapping("/links/{id}/click")
    public Map<String, Long> click(@PathVariable String id) {
        return Map.of("clicks", service.click(id));
    }

    @GetMapping("/tags")
    public List<LinkService.TagCount> tags() {
        return service.tags();
    }
}
