package io.github.dalejherring.linkindex.video;

import io.github.dalejherring.linkindex.link.VideoUrl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.hamcrest.Matchers.startsWith;

class OEmbedClientTest {

    private static final OEmbedProperties PROPS = new OEmbedProperties(true,
            URI.create("https://www.youtube.com/oembed"), URI.create("https://vimeo.com/api/oembed.json"), Duration.ofSeconds(2));

    private MockRestServiceServer server;
    private OEmbedClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new OEmbedClient(builder.build(), PROPS);
    }

    @Test
    void readsTitleAndChannelFromYouTube() {
        server.expect(once(), requestTo(startsWith("https://www.youtube.com/oembed")))
                .andExpect(queryParam("format", "json"))
                .andExpect(queryParam("url", "https%3A%2F%2Fwww.youtube.com%2Fwatch%3Fv%3D3c66w6fVqOI"))
                .andRespond(withSuccess("""
                        {"title":"ＬＯＣＡＬ５８ＴＶ -  Contingency","author_name":"LOCAL58TV",
                         "author_url":"https://www.youtube.com/@LOCAL58TV","type":"video","height":113}""",
                        MediaType.APPLICATION_JSON));

        VideoInfo info = client.lookup(VideoUrl.parse("https://youtu.be/3c66w6fVqOI")).orElseThrow();
        assertThat(info.title()).isEqualTo("ＬＯＣＡＬ５８ＴＶ -  Contingency");
        assertThat(info.author()).isEqualTo("LOCAL58TV");

        // the second lookup comes from the cache: the mock server would fail on a second request
        assertThat(client.lookup(VideoUrl.parse("https://www.youtube.com/watch?v=3c66w6fVqOI"))).isPresent();
        server.verify();
    }

    @Test
    void vimeoUsesItsOwnEndpoint() {
        server.expect(once(), requestTo(startsWith("https://vimeo.com/api/oembed.json")))
                .andRespond(withSuccess("{\"title\":\"A short film\",\"author_name\":\"Someone\"}", MediaType.APPLICATION_JSON));
        assertThat(client.lookup(VideoUrl.parse("https://vimeo.com/76979871"))).get()
                .extracting(VideoInfo::author).isEqualTo("Someone");
        server.verify();
    }

    @Test
    void aPrivateOrDeletedVideoIsJustNotFound() {
        server.expect(once(), requestTo(startsWith("https://www.youtube.com/oembed")))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED));
        assertThat(client.lookup(VideoUrl.parse("https://youtu.be/xxxxxxxxxxx"))).isEmpty();
    }

    @Test
    void otherSitesAreNotLookedUp() {
        assertThat(client.lookup(VideoUrl.parse("https://archive.org/details/tape"))).isEmpty();
        server.verify();
    }

    @Test
    void lookupsCanBeTurnedOff() {
        OEmbedClient off = new OEmbedClient(RestClient.builder().build(),
                new OEmbedProperties(false, PROPS.youtubeUrl(), PROPS.vimeoUrl(), PROPS.timeout()));
        assertThat(off.lookup(VideoUrl.parse("https://youtu.be/3c66w6fVqOI"))).isEmpty();
    }
}
