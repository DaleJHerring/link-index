package io.github.dalejherring.linkindex.seed;

import io.github.dalejherring.linkindex.collection.CollectionRepository;
import io.github.dalejherring.linkindex.link.Link;
import io.github.dalejherring.linkindex.link.LinkRepository;
import io.github.dalejherring.linkindex.link.LinkStatus;
import io.github.dalejherring.linkindex.link.Provider;
import io.github.dalejherring.linkindex.settings.SettingsRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "linkindex.seed.enabled=true",
        "spring.datasource.url=jdbc:h2:mem:linkindex-seed;DB_CLOSE_DELAY=-1"
})
class SeedLoaderTest {

    @Autowired LinkRepository links;
    @Autowired CollectionRepository collections;
    @Autowired SettingsRepository settings;
    @Autowired SeedMarkRepository marks;
    @Autowired SeedLoader loader;

    @Test
    void anEmptyDatabaseGetsTheStarterCatalogOnce() throws Exception {
        List<Link> all = links.findAll().stream().filter(l -> l.getStatus() != LinkStatus.PENDING).toList();
        assertThat(all).hasSize(12);
        assertThat(collections.count()).isEqualTo(4);
        assertThat(settings.findAll()).singleElement().extracting("siteName").isEqualTo("Analog Horror Index");

        assertThat(all).allMatch(l -> l.getStatus() == LinkStatus.APPROVED);
        assertThat(all).allMatch(l -> l.getProvider() == Provider.YOUTUBE);
        assertThat(all).allMatch(l -> !l.getNote().isBlank() && !l.getSeriesStatus().isBlank());
        assertThat(all).allMatch(l -> collections.existsById(l.getCollection()));
        assertThat(all).filteredOn(Link::isFeatured).hasSize(3);

        loader.run(new DefaultApplicationArguments());
        assertThat(links.count()).isEqualTo(12 + 37);
    }

    @Test
    void theCandidatesWaitInTheReviewQueue() throws Exception {
        List<Link> queue = links.findByStatus(LinkStatus.PENDING);
        assertThat(queue).hasSize(37);
        assertThat(queue).allMatch(l -> l.getProvider() == Provider.YOUTUBE);
        assertThat(queue).allMatch(l -> !l.isFeatured() && l.getChannelCheckedAt() == null);
        assertThat(queue).allMatch(l -> !l.getSeries().isBlank() && l.getWatchOrder() > 0);
        assertThat(queue).allMatch(l -> !l.getNote().isBlank() && !l.getSeriesStatus().isBlank());
        assertThat(queue).allMatch(l -> collections.existsById(l.getCollection()));
        assertThat(queue.stream().map(l -> l.getSeries() + " " + l.getWatchOrder()).collect(Collectors.toSet()))
                .containsExactlyInAnyOrder("LOCAL58 3", "LOCAL58 4",
                        "Backrooms (Kane Pixels) 1", "Backrooms (Kane Pixels) 2", "Backrooms (Kane Pixels) 3", "Backrooms (Kane Pixels) 4",
                        "Petscop 1", "Petscop 2", "Petscop 3", "Petscop 4", "Petscop 5", "Petscop 6",
                        "Petscop 7", "Petscop 8", "Petscop 9", "Petscop 10",
                        "The Walten Files 1", "The Walten Files 2", "The Walten Files 3", "The Walten Files 4", "The Walten Files 5",
                        "Vita Carnis 1", "Vita Carnis 11", "Angel Hare 1", "Angel Hare 8", "Angel Hare 14",
                        "Don't Hug Me I'm Scared 1", "Don't Hug Me I'm Scared 2", "Don't Hug Me I'm Scared 3",
                        "Don't Hug Me I'm Scared 4", "Don't Hug Me I'm Scared 5", "Don't Hug Me I'm Scared 6",
                        "Ben Drowned 1", "Ben Drowned 2", "Ben Drowned 3", "Ben Drowned 4", "Ben Drowned 5");

        // each candidate's channel is the one its series' approved parts come from, or, for a series that
        // has no approved part yet, the one channel all its candidates share
        Set<String> seriesChannels = links.findByStatus(LinkStatus.APPROVED).stream()
                .map(l -> l.getSeries() + "|" + l.getAuthor()).collect(Collectors.toSet());
        seriesChannels.addAll(Set.of("The Walten Files|The Walten Files", "Vita Carnis|Darian Quilloy", "Angel Hare|The East Patch",
                "Don't Hug Me I'm Scared|Don't Hug Me .I'm Scared", "Ben Drowned|Jadusable"));
        assertThat(queue).allMatch(l -> seriesChannels.contains(l.getSeries() + "|" + l.getAuthor()));
        // and no two parts of a series share a place in the watch order
        assertThat(links.findAll().stream().filter(l -> l.getWatchOrder() > 0)
                .map(l -> l.getSeries() + " " + l.getWatchOrder()).distinct().count())
                .isEqualTo(links.findAll().stream().filter(l -> l.getWatchOrder() > 0).count());
    }

    @Test
    void candidatesReachAnExistingDatabaseOnceAndStayDeletedWhenDeleted() throws Exception {
        // a database from before the candidates: catalog only, no mark
        links.findByStatus(LinkStatus.PENDING).forEach(links::delete);
        marks.deleteAll();
        loader.run(new DefaultApplicationArguments());
        assertThat(links.findByStatus(LinkStatus.PENDING)).hasSize(37);
        assertThat(links.count()).isEqualTo(49);

        // the owner deletes one; restarting doesn't bring it back
        links.deleteById("l-jh09uIN6tl0");
        loader.run(new DefaultApplicationArguments());
        assertThat(links.findByStatus(LinkStatus.PENDING)).hasSize(36);
        assertThat(marks.findAll()).extracting("batch")
                .containsExactlyInAnyOrder("series-gaps-2026-12-16", "petscop-gaps-2026-12-23", "five-more-guides-2026-12-23");

        // put the database back as the other tests expect it
        marks.deleteAll();
        loader.run(new DefaultApplicationArguments());
        assertThat(links.findByStatus(LinkStatus.PENDING)).hasSize(37);
    }

    @Test
    void aNewBatchReachesADatabaseThatAlreadyHasTheEarlierOne() throws Exception {
        links.findByStatus(LinkStatus.PENDING).stream().filter(l -> l.getSeries().equals("Petscop") && l.getWatchOrder() > 3)
                .forEach(links::delete);
        marks.deleteById("petscop-gaps-2026-12-23");
        links.deleteById("l-jh09uIN6tl0");  // rejected from the first batch: stays gone
        loader.run(new DefaultApplicationArguments());
        assertThat(links.findByStatus(LinkStatus.PENDING)).hasSize(36);
        assertThat(links.existsById("l-RAM0bcJnijg")).isTrue();
        assertThat(links.existsById("l-jh09uIN6tl0")).isFalse();

        marks.deleteAll();
        loader.run(new DefaultApplicationArguments());
        assertThat(links.findByStatus(LinkStatus.PENDING)).hasSize(37);
    }
}
