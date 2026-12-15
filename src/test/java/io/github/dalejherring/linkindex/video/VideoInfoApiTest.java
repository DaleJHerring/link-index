package io.github.dalejherring.linkindex.video;

import io.github.dalejherring.linkindex.ApiTestSupport;
import io.github.dalejherring.linkindex.link.VideoUrl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.Map;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Title and channel come from YouTube when a link is added (OEmbedClient is mocked here). */
class VideoInfoApiTest extends ApiTestSupport {

    private static final String VIDEO = "https://youtu.be/3c66w6fVqOI";

    @MockitoBean
    OEmbedClient oembed;

    @BeforeEach
    void youtubeKnowsThisVideo() {
        when(oembed.lookup(any(VideoUrl.class))).thenReturn(Optional.empty());
        when(oembed.lookup(VideoUrl.parse(VIDEO)))
                .thenReturn(Optional.of(new VideoInfo("LOCAL58TV - Contingency", "LOCAL58TV", "https://www.youtube.com/@LOCAL58TV")));
    }

    @Test
    void theFormCanAskForTitleAndChannel() throws Exception {
        mvc.perform(get("/api/video-info").param("url", VIDEO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.found").value(true))
                .andExpect(jsonPath("$.title").value("LOCAL58TV - Contingency"))
                .andExpect(jsonPath("$.author").value("LOCAL58TV"))
                .andExpect(jsonPath("$.provider").value("youtube"))
                .andExpect(jsonPath("$.videoId").value("3c66w6fVqOI"));
        mvc.perform(get("/api/video-info").param("url", "https://youtu.be/xxxxxxxxxxx"))
                .andExpect(jsonPath("$.found").value(false));
        mvc.perform(get("/api/video-info").param("url", "http://example.com"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void theOwnerCanLeaveTitleAndChannelBlank() throws Exception {
        mvc.perform(post("/api/links").with(owner()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(body(Map.of("url", VIDEO))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("LOCAL58TV - Contingency"))
                .andExpect(jsonPath("$.author").value("LOCAL58TV"));
    }

    @Test
    void theOwnersOwnWordsWin() throws Exception {
        mvc.perform(post("/api/links").with(owner()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("url", VIDEO, "title", "Contingency", "author", "LOCAL58"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Contingency"))
                .andExpect(jsonPath("$.author").value("LOCAL58"));
    }

    @Test
    void aVisitorCannotClaimSomeoneElsesChannel() throws Exception {
        when(oembed.lookup(VideoUrl.parse("https://youtu.be/ccccccccccc")))
                .thenReturn(Optional.of(new VideoInfo("Contingency", "TapeFanReacts", "")));
        mvc.perform(post("/api/links").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("url", "https://youtu.be/ccccccccccc", "title", "Contingency", "author", "LOCAL58TV"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("pending"))
                .andExpect(jsonPath("$.author").value("TapeFanReacts"))
                .andExpect(jsonPath("$.flags[0]").value("reaction"));
    }

    @Test
    void withoutATitleFromAnywhereItIsRefused() throws Exception {
        mvc.perform(post("/api/links").with(owner()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("url", "https://youtu.be/xxxxxxxxxxx"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Give the video a title."));
    }
}
