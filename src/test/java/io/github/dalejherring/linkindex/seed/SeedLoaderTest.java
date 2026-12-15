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

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "linkindex.seed.enabled=true",
        "spring.datasource.url=jdbc:h2:mem:linkindex-seed;DB_CLOSE_DELAY=-1"
})
class SeedLoaderTest {

    @Autowired LinkRepository links;
    @Autowired CollectionRepository collections;
    @Autowired SettingsRepository settings;
    @Autowired SeedLoader loader;

    @Test
    void anEmptyDatabaseGetsTheStarterCatalogOnce() throws Exception {
        List<Link> all = links.findAll();
        assertThat(all).hasSize(12);
        assertThat(collections.count()).isEqualTo(4);
        assertThat(settings.findAll()).singleElement().extracting("siteName").isEqualTo("Analog Horror Index");

        assertThat(all).allMatch(l -> l.getStatus() == LinkStatus.APPROVED);
        assertThat(all).allMatch(l -> l.getProvider() == Provider.YOUTUBE);
        assertThat(all).allMatch(l -> !l.getNote().isBlank() && !l.getSeriesStatus().isBlank());
        assertThat(all).allMatch(l -> collections.existsById(l.getCollection()));
        assertThat(all).filteredOn(Link::isFeatured).hasSize(3);

        loader.run(new DefaultApplicationArguments());
        assertThat(links.count()).isEqualTo(12);
    }
}
