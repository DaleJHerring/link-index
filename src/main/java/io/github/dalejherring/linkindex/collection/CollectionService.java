package io.github.dalejherring.linkindex.collection;

import io.github.dalejherring.linkindex.link.Link;
import io.github.dalejherring.linkindex.link.LinkRepository;
import io.github.dalejherring.linkindex.web.ApiException;
import io.github.dalejherring.linkindex.web.Ids;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
@Transactional
public class CollectionService {

    private final CollectionRepository collections;
    private final LinkRepository links;

    public CollectionService(CollectionRepository collections, LinkRepository links) {
        this.collections = collections;
        this.links = links;
    }

    @Transactional(readOnly = true)
    public List<LinkCollection> list() {
        return collections.findAll().stream()
                .sorted(Comparator.comparingInt(LinkCollection::getOrder)
                        .thenComparing(LinkCollection::getName, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    public LinkCollection create(CollectionRequest req) {
        String name = req.name() == null ? "" : req.name().trim();
        if (name.isEmpty()) throw ApiException.badRequest("Give the collection a name.");
        requireUniqueName(name, null);
        int order = req.order() != null ? req.order() : collections.findAll().stream()
                .mapToInt(LinkCollection::getOrder).max().orElse(-1) + 1;
        String description = req.description() == null ? "" : req.description().trim();
        return collections.save(new LinkCollection(Ids.next("c"), name, description, order));
    }

    public LinkCollection update(String id, CollectionRequest req) {
        LinkCollection c = find(id);
        if (req.name() != null) {
            String name = req.name().trim();
            if (name.isEmpty()) throw ApiException.badRequest("Give the collection a name.");
            requireUniqueName(name, id);
            c.setName(name);
        }
        if (req.description() != null) c.setDescription(req.description().trim());
        if (req.order() != null) c.setOrder(req.order());
        return c;
    }

    /** Deletes the collection and takes its links off it; the links themselves stay. */
    public void delete(String id) {
        LinkCollection c = find(id);
        for (Link l : links.findByCollection(c.getId())) l.setCollection("");
        collections.delete(c);
    }

    private LinkCollection find(String id) {
        return collections.findById(id)
                .orElseThrow(() -> ApiException.notFound("That collection no longer exists."));
    }

    private void requireUniqueName(String name, String exceptId) {
        collections.findByNameIgnoreCase(name)
                .filter(other -> !other.getId().equals(exceptId))
                .ifPresent(other -> {
                    throw ApiException.conflict("A collection named “" + other.getName() + "” already exists.");
                });
    }
}
