package io.github.dalejherring.linkindex.collection;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

/** Reading collections is public; creating, editing and deleting them is owner-only (see SecurityConfig). */
@RestController
@RequestMapping("/api/collections")
public class CollectionController {

    private final CollectionService service;

    public CollectionController(CollectionService service) {
        this.service = service;
    }

    @GetMapping
    public List<LinkCollection> list() {
        return service.list();
    }

    @PostMapping
    public ResponseEntity<LinkCollection> create(@Valid @RequestBody CollectionRequest req) {
        LinkCollection c = service.create(req);
        return ResponseEntity.created(URI.create("/api/collections/" + c.getId())).body(c);
    }

    @PatchMapping("/{id}")
    public LinkCollection update(@PathVariable String id, @Valid @RequestBody CollectionRequest req) {
        return service.update(id, req);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        service.delete(id);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
}
