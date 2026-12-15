package io.github.dalejherring.linkindex.link;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.InputStream;
import java.time.Instant;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class LinkReviewTest {

    private final LinkReview review = new LinkReview();
    private final Set<String> known = Set.of("local58tv", "kane pixels");

    private static Link link(String title, String author) {
        Link l = new Link("l-test", VideoUrl.parse("https://youtu.be/3c66w6fVqOI"), title, LinkStatus.PENDING, Instant.now());
        l.setAuthor(author);
        return l;
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "ALL LOCAL 58 TAPES IN ORDER                         | COMPILATION",
            "Top 10 Scariest Analog Horror Series                | COMPILATION",
            "Backrooms full series compilation                   | COMPILATION",
            "Reacting to LOCAL58 for the first time              | REACTION",
            "LOCAL58 Explained - Every Secret                    | REACTION",
            "Gemini Home Entertainment theory and analysis       | REACTION",
            "Contingency (reupload, not mine)                    | REUPLOAD",
            "Weather Service - mirror                            | REUPLOAD",
            "Too Many Cooks slowed + reversed                    | REUPLOAD"
    })
    void contentFlagsComeFromTheTitle(String title, ReviewFlag expected) {
        assertThat(review.flags(link(title, "LOCAL58TV"), known)).contains(expected);
    }

    @Test
    void reactionChannelsAreCaughtByTheirName() {
        assertThat(review.flags(link("Contingency", "SomeoneReacts"), known)).contains(ReviewFlag.REACTION);
    }

    @Test
    void aKnownChannelWithAPlainTitleHasNoFlags() {
        assertThat(review.flags(link("Backrooms - First Contact", "Kane Pixels"), known)).isEmpty();
    }

    @Test
    void channelsAreCheckedAgainstApprovedLinks() {
        assertThat(review.flags(link("Petscop 2", "Petscop"), known)).containsExactly(ReviewFlag.NEW_CHANNEL);
        assertThat(review.flags(link("Petscop 2", " "), known)).containsExactly(ReviewFlag.NO_CHANNEL);
        assertThat(review.flags(link("Contingency", "local58TV"), known)).isEmpty();
    }

    @Test
    void noStarterCatalogTitleTripsAContentFlag() throws Exception {
        try (InputStream in = getClass().getResourceAsStream("/seed/seed.json")) {
            JsonNode seed = new ObjectMapper().readTree(in);
            for (JsonNode l : seed.get("links")) {
                Link link = link(l.get("title").asText(), l.get("author").asText());
                assertThat(review.flags(link, Set.of(l.get("author").asText().toLowerCase())))
                        .as(l.get("title").asText())
                        .isEmpty();
            }
        }
    }
}
