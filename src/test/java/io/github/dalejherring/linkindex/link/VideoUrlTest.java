package io.github.dalejherring.linkindex.link;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class VideoUrlTest {

    @ParameterizedTest
    @ValueSource(strings = {
            "https://www.youtube.com/watch?v=3c66w6fVqOI",
            "https://youtube.com/watch?v=3c66w6fVqOI&t=42s",
            "https://youtu.be/3c66w6fVqOI",
            "https://www.youtube.com/shorts/3c66w6fVqOI",
            "https://www.youtube.com/embed/3c66w6fVqOI",
            "https://m.youtube.com/watch?v=3c66w6fVqOI"
    })
    void everyYouTubeFormBecomesTheSameCanonicalLink(String raw) {
        VideoUrl v = VideoUrl.parse(raw);
        assertThat(v.provider()).isEqualTo(Provider.YOUTUBE);
        assertThat(v.videoId()).isEqualTo("3c66w6fVqOI");
        assertThat(v.url()).isEqualTo("https://www.youtube.com/watch?v=3c66w6fVqOI");
        assertThat(v.key()).isEqualTo("youtube:3c66w6fVqOI");
    }

    @Test
    void vimeoKeepsItsAddressAndNumericId() {
        VideoUrl v = VideoUrl.parse("https://vimeo.com/76979871");
        assertThat(v.provider()).isEqualTo(Provider.VIMEO);
        assertThat(v.videoId()).isEqualTo("76979871");
        assertThat(v.key()).isEqualTo("vimeo:76979871");
    }

    @Test
    void otherSitesAreAllowedAndKeyedByAddress() {
        VideoUrl v = VideoUrl.parse("https://archive.org/details/Some_Tape/");
        assertThat(v.provider()).isEqualTo(Provider.OTHER);
        assertThat(v.videoId()).isEmpty();
        assertThat(v.key()).isEqualTo("archive.org/details/some_tape");
    }

    @Test
    void plainHttpIsRefused() {
        assertThatThrownBy(() -> VideoUrl.parse("http://www.youtube.com/watch?v=3c66w6fVqOI"))
                .isInstanceOf(VideoUrl.InvalidVideoUrlException.class)
                .hasMessageContaining("https://");
    }

    @Test
    void youTubeAddressWithoutAnIdIsRefused() {
        assertThatThrownBy(() -> VideoUrl.parse("https://www.youtube.com/@LOCAL58TV"))
                .isInstanceOf(VideoUrl.InvalidVideoUrlException.class)
                .hasMessageContaining("no video id");
    }

    @Test
    void blankAddressIsRefused() {
        assertThatThrownBy(() -> VideoUrl.parse("  "))
                .isInstanceOf(VideoUrl.InvalidVideoUrlException.class);
    }

    @Test
    void tagsAreCleanedUpTheSameWayAsInTheBrowser() {
        assertThat(Tags.normalize(List.of(" #Local-58 ", "VHS", "vhs", "two   words, split here")))
                .containsExactly("local-58", "vhs", "two words", "split here");
    }

    @Test
    void tagsStopAtFifteen() {
        List<String> many = java.util.stream.IntStream.range(0, 30).mapToObj(i -> "t" + i).toList();
        assertThat(Tags.normalize(many)).hasSize(Tags.MAX_TAGS);
    }
}
