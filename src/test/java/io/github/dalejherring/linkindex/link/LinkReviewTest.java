package io.github.dalejherring.linkindex.link;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.InputStream;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class LinkReviewTest {

    private final LinkReview review = new LinkReview();
    private final LinkReview.Context known = new LinkReview.Context(Set.of("local58tv", "kane pixels"), Map.of());

    /** A pending link whose channel YouTube has confirmed, so only the rule under test can flag it. */
    private static Link link(String title, String author) {
        Link l = new Link("l-test", VideoUrl.parse("https://youtu.be/3c66w6fVqOI"), title, LinkStatus.PENDING, Instant.now());
        l.setAuthor(author);
        l.setChannelCheckedAt(Instant.now());
        return l;
    }

    private static Link approved(String id, String series, String author) {
        Link l = new Link(id, VideoUrl.parse("https://youtu.be/" + id), id, LinkStatus.APPROVED, Instant.now());
        l.setSeries(series);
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
                LinkReview.Context context = new LinkReview.Context(Set.of(l.get("author").asText().toLowerCase()), Map.of());
                assertThat(review.flags(link, context))
                        .as(l.get("title").asText())
                        .isEmpty();
            }
        }
    }

    @Test
    void aPartFromAnotherChannelThanTheRestOfItsSeriesIsFlagged() {
        LinkReview.Context context = review.context(List.of(
                approved("aaaaaaaaaaa", "Petscop", "Petscop"),
                approved("bbbbbbbbbbb", "LOCAL58", "LOCAL58TV")));
        Link reupload = link("Petscop 4", "Retro Horror Archive");
        reupload.setSeries(" petscop ");
        assertThat(review.flags(reupload, context))
                .containsExactlyInAnyOrder(ReviewFlag.NEW_CHANNEL, ReviewFlag.SERIES_CHANNEL);

        // a channel the index knows, but from another series, still doesn't belong to this one
        Link wrongSeries = link("Petscop 4", "LOCAL58TV");
        wrongSeries.setSeries("Petscop");
        assertThat(review.flags(wrongSeries, context)).containsExactly(ReviewFlag.SERIES_CHANNEL);

        Link own = link("Petscop 4", "Petscop");
        own.setSeries("Petscop");
        assertThat(review.flags(own, context)).isEmpty();

        // a series with no approved parts yet has nothing to compare with
        Link firstOfItsSeries = link("Marble Hornets Entry #2", "Petscop");
        firstOfItsSeries.setSeries("Marble Hornets");
        assertThat(review.flags(firstOfItsSeries, context)).isEmpty();
    }

    @Test
    void aLinkWaitingForReviewNeedsItsChannelConfirmed() {
        LinkReview.Context context = review.context(List.of(approved("aaaaaaaaaaa", "Petscop", "Petscop")));
        Link pending = new Link("l-p", VideoUrl.parse("https://youtu.be/6e6RK8o1fcs"), "Petscop", LinkStatus.PENDING, Instant.now());
        pending.setAuthor("Petscop");
        pending.setSeries("Petscop");
        assertThat(review.flags(pending, context)).containsExactly(ReviewFlag.UNCHECKED);

        pending.setChannelCheckedAt(Instant.now());
        assertThat(review.flags(pending, context)).isEmpty();

        // approved links were vetted by the owner; addresses outside YouTube and Vimeo can't be looked up
        Link live = approved("ccccccccccc", "Petscop", "Petscop");
        assertThat(review.flags(live, context)).doesNotContain(ReviewFlag.UNCHECKED);
        Link elsewhere = new Link("l-o", VideoUrl.parse("https://example.com/tape"), "Tape", LinkStatus.PENDING, Instant.now());
        elsewhere.setAuthor("Petscop");
        assertThat(review.flags(elsewhere, context)).doesNotContain(ReviewFlag.UNCHECKED);
    }
}
