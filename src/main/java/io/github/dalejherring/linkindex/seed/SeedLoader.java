package io.github.dalejherring.linkindex.seed;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.dalejherring.linkindex.collection.CollectionRepository;
import io.github.dalejherring.linkindex.collection.LinkCollection;
import io.github.dalejherring.linkindex.link.Link;
import io.github.dalejherring.linkindex.link.LinkRepository;
import io.github.dalejherring.linkindex.link.LinkStatus;
import io.github.dalejherring.linkindex.link.Tags;
import io.github.dalejherring.linkindex.link.VideoUrl;
import io.github.dalejherring.linkindex.settings.SettingsRepository;
import io.github.dalejherring.linkindex.settings.SiteSettings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.util.List;

/**
 * Loads seed/seed.json.
 * <ul>
 * <li>links: the starter catalog (12 analog horror links in 4 collections, all from the creators' own
 * channels), loaded approved into an empty database only.</li>
 * <li>candidates: videos found for gaps in a series, loaded once per batch into the owner's review
 * queue as pending, into new and existing databases alike. Their channels come from outside sources,
 * so each one waits for the owner to press Check channel (LinkService.check) and approve it.</li>
 * </ul>
 * Turn it off with linkindex.seed.enabled=false.
 */
@Component
public class SeedLoader implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SeedLoader.class);

    record Seed(SeedSettings settings, List<SeedCollection> collections, List<SeedLink> links,
                List<SeedCandidates> candidates) {
    }

    record SeedSettings(String siteName, String tagline, String accent) {
    }

    record SeedCollection(String id, String name, String description, int order) {
    }

    record SeedLink(String id, String url, String title, String author, String description, List<String> tags,
                    String collection, boolean featured, String series, int watchOrder, String seriesStatus,
                    String note, Instant createdAt) {
    }

    /** batch names the set, so it loads once; renaming it loads the set again. */
    record SeedCandidates(String batch, List<SeedLink> links) {
    }

    private final LinkRepository links;
    private final CollectionRepository collections;
    private final SettingsRepository settings;
    private final SeedMarkRepository marks;
    private final ObjectMapper json;
    private final Resource source;
    private final boolean enabled;

    public SeedLoader(LinkRepository links, CollectionRepository collections, SettingsRepository settings,
                      SeedMarkRepository marks, ObjectMapper json,
                      @Value("${linkindex.seed.location:classpath:seed/seed.json}") Resource source,
                      @Value("${linkindex.seed.enabled:true}") boolean enabled) {
        this.links = links;
        this.collections = collections;
        this.settings = settings;
        this.marks = marks;
        this.json = json;
        this.source = source;
        this.enabled = enabled;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws IOException {
        if (!enabled) return;
        Seed seed;
        try (InputStream in = source.getInputStream()) {
            seed = json.readValue(in, Seed.class);
        }
        if (links.count() == 0) loadCatalog(seed);
        if (seed.candidates() != null) seed.candidates().forEach(this::loadCandidates);
    }

    private void loadCatalog(Seed seed) {
        if (seed.settings() != null && settings.count() == 0) {
            settings.save(new SiteSettings(seed.settings().siteName(), seed.settings().tagline(),
                    seed.settings().accent() == null ? "" : seed.settings().accent()));
        }
        for (SeedCollection c : seed.collections()) {
            if (!collections.existsById(c.id())) {
                collections.save(new LinkCollection(c.id(), c.name(), nz(c.description()), c.order()));
            }
        }
        for (SeedLink s : seed.links()) links.save(toLink(s, LinkStatus.APPROVED));
        log.info("Seeded {} links in {} collections.", seed.links().size(), seed.collections().size());
    }

    private void loadCandidates(SeedCandidates batch) {
        if (batch.batch() == null || batch.batch().isBlank() || batch.links() == null
                || marks.existsById(batch.batch())) {
            return;
        }
        int added = 0;
        for (SeedLink s : batch.links()) {
            Link l = toLink(s, LinkStatus.PENDING);
            // already on the index (approved, pending or rejected): leave it as the owner left it
            if (links.findByVideoKey(l.getVideoKey()).isPresent() || links.existsById(l.getId())) continue;
            // a collection the owner has since deleted: leave the link out of any collection
            if (!l.getCollection().isEmpty() && !collections.existsById(l.getCollection())) l.setCollection("");
            l.setFeatured(false);
            links.save(l);
            added++;
        }
        marks.save(new SeedMark(batch.batch(), Instant.now()));
        log.info("Added {} of {} candidates from \"{}\" to the review queue.", added, batch.links().size(), batch.batch());
    }

    private static Link toLink(SeedLink s, LinkStatus status) {
        Link l = new Link(s.id(), VideoUrl.parse(s.url()), s.title(), status,
                s.createdAt() == null ? Instant.now() : s.createdAt());
        l.setAuthor(nz(s.author()));
        l.setDescription(nz(s.description()));
        l.setTags(Tags.normalize(s.tags()));
        l.setCollection(nz(s.collection()));
        l.setFeatured(s.featured());
        l.setSeries(nz(s.series()));
        l.setWatchOrder(s.watchOrder());
        l.setSeriesStatus(nz(s.seriesStatus()));
        l.setNote(nz(s.note()));
        return l;
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }
}
