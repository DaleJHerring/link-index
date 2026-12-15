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
 * Fills an empty database with the starter catalog in seed/seed.json (12 analog horror links in
 * 4 collections, all from the creators' own channels). Does nothing once any link exists.
 * Turn it off with linkindex.seed.enabled=false.
 */
@Component
public class SeedLoader implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SeedLoader.class);

    record Seed(SeedSettings settings, List<SeedCollection> collections, List<SeedLink> links) {
    }

    record SeedSettings(String siteName, String tagline, String accent) {
    }

    record SeedCollection(String id, String name, String description, int order) {
    }

    record SeedLink(String id, String url, String title, String author, String description, List<String> tags,
                    String collection, boolean featured, String series, int watchOrder, String seriesStatus,
                    String note, Instant createdAt) {
    }

    private final LinkRepository links;
    private final CollectionRepository collections;
    private final SettingsRepository settings;
    private final ObjectMapper json;
    private final Resource source;
    private final boolean enabled;

    public SeedLoader(LinkRepository links, CollectionRepository collections, SettingsRepository settings,
                      ObjectMapper json,
                      @Value("${linkindex.seed.location:classpath:seed/seed.json}") Resource source,
                      @Value("${linkindex.seed.enabled:true}") boolean enabled) {
        this.links = links;
        this.collections = collections;
        this.settings = settings;
        this.json = json;
        this.source = source;
        this.enabled = enabled;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws IOException {
        if (!enabled || links.count() > 0) return;
        Seed seed;
        try (InputStream in = source.getInputStream()) {
            seed = json.readValue(in, Seed.class);
        }
        if (seed.settings() != null && settings.count() == 0) {
            settings.save(new SiteSettings(seed.settings().siteName(), seed.settings().tagline(),
                    seed.settings().accent() == null ? "" : seed.settings().accent()));
        }
        for (SeedCollection c : seed.collections()) {
            if (!collections.existsById(c.id())) {
                collections.save(new LinkCollection(c.id(), c.name(), nz(c.description()), c.order()));
            }
        }
        for (SeedLink s : seed.links()) {
            Link l = new Link(s.id(), VideoUrl.parse(s.url()), s.title(), LinkStatus.APPROVED,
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
            links.save(l);
        }
        log.info("Seeded {} links in {} collections.", seed.links().size(), seed.collections().size());
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }
}
