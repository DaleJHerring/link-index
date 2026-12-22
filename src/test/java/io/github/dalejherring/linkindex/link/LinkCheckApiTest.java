package io.github.dalejherring.linkindex.link;

import com.fasterxml.jackson.databind.JsonNode;
import io.github.dalejherring.linkindex.ApiTestSupport;
import io.github.dalejherring.linkindex.video.OEmbedClient;
import io.github.dalejherring.linkindex.video.VideoInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** POST /api/links/{id}/check: the owner confirms a link's channel with YouTube (OEmbedClient is mocked). */
class LinkCheckApiTest extends ApiTestSupport {

    private static final String PART_1 = "https://www.youtube.com/watch?v=6e6RK8o1fcs";
    private static final String PART_2 = "https://www.youtube.com/watch?v=teJDdkWHAdw";

    @MockitoBean
    OEmbedClient oembed;

    @BeforeEach
    void youtubeIsDownUnlessATestSaysOtherwise() {
        when(oembed.lookup(any(VideoUrl.class))).thenReturn(Optional.empty());
    }

    /** The approved part 11 that tells the index which channel Petscop comes from. */
    private void approvedPart11() throws Exception {
        addLink(Map.of("url", "https://youtu.be/nXHUw2nw6aA", "title", "Petscop 11", "author", "Petscop", "series", "Petscop"));
    }

    /** A pending link added the way seeded candidates arrive: channel from an outside source, unchecked. */
    private String pendingCandidate(String url, String title, String author) throws Exception {
        return addLink(Map.of("url", url, "title", title, "author", author, "series", "Petscop", "status", "pending"))
                .get("id").asText();
    }

    private JsonNode check(String id) throws Exception {
        return read(mvc.perform(post("/api/links/" + id + "/check").with(owner()).with(csrf()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
    }

    @Test
    void anUncheckedCandidateWaitsForConfirmation() throws Exception {
        approvedPart11();
        String id = pendingCandidate(PART_1, "Petscop", "Petscop");

        JsonNode queue = read(mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .get("/api/links").param("status", "pending").with(owner()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(queue.get("items").get(0).get("flags").toString()).isEqualTo("[\"unchecked\"]");
        assertThat(queue.get("items").get(0).get("channelCheckedAt").isNull()).isTrue();

        mvc.perform(patch("/api/links/" + id).with(owner()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(body(Map.of("status", "approved"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("needs_confirmation"));
    }

    @Test
    void checkingSavesTheChannelYouTubeGivesAndClearsTheFlag() throws Exception {
        approvedPart11();
        String id = pendingCandidate(PART_1, "Petscop", "petscop");
        when(oembed.lookup(VideoUrl.parse(PART_1)))
                .thenReturn(Optional.of(new VideoInfo("Petscop", "Petscop", "https://www.youtube.com/@Petscop")));

        JsonNode r = check(id);
        assertThat(r.get("found").get("title").asText()).isEqualTo("Petscop");
        assertThat(r.get("found").get("author").asText()).isEqualTo("Petscop");
        assertThat(r.get("link").get("author").asText()).isEqualTo("Petscop");
        assertThat(r.get("link").get("title").asText()).isEqualTo("Petscop");
        assertThat(r.get("link").get("channelCheckedAt").isTextual()).isTrue();
        assertThat(r.get("link").get("flags")).isEmpty();

        // nothing left to confirm: it goes live without "confirm"
        mvc.perform(patch("/api/links/" + id).with(owner()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(body(Map.of("status", "approved"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("approved"));
    }

    @Test
    void aReUploadShowsUpWhenChecked() throws Exception {
        approvedPart11();
        String id = pendingCandidate(PART_2, "Petscop 2", "Petscop");
        when(oembed.lookup(VideoUrl.parse(PART_2)))
                .thenReturn(Optional.of(new VideoInfo("Petscop 2", "Retro Horror Archive", "")));

        JsonNode link = check(id).get("link");
        assertThat(link.get("author").asText()).isEqualTo("Retro Horror Archive");
        assertThat(link.get("flags").toString()).isEqualTo("[\"new-channel\",\"series-channel\"]");
    }

    @Test
    void whenYouTubeDoesNotAnswerTheOwnerIsToldToCheckByHand() throws Exception {
        String id = pendingCandidate(PART_1, "Petscop", "Petscop");
        mvc.perform(post("/api/links/" + id + "/check").with(owner()).with(csrf()))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.error").value("lookup_failed"))
                .andExpect(jsonPath("$.message").value(
                        "YouTube didn't answer, so the channel can't be checked from here. Open the video and check who uploaded it."));
        assertThat(links.findById(id).orElseThrow().getChannelCheckedAt()).isNull();
    }

    @Test
    void onlyTheOwnerCanCheckAndOnlyVideoSitesCanBeChecked() throws Exception {
        String id = pendingCandidate(PART_1, "Petscop", "Petscop");
        mvc.perform(post("/api/links/" + id + "/check").with(csrf()))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/links/" + id + "/check").with(owner()))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/links/l-missing/check").with(owner()).with(csrf()))
                .andExpect(status().isNotFound());

        String other = addLink(Map.of("url", "https://example.com/tape", "title", "Tape", "status", "pending"))
                .get("id").asText();
        mvc.perform(post("/api/links/" + other + "/check").with(owner()).with(csrf()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void aSuggestionWhoseChannelCameFromYouTubeIsAlreadyChecked() throws Exception {
        when(oembed.lookup(VideoUrl.parse(PART_1)))
                .thenReturn(Optional.of(new VideoInfo("Petscop", "Petscop", "")));
        mvc.perform(post("/api/links").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(body(Map.of("url", PART_1))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("pending"))
                .andExpect(jsonPath("$.channelCheckedAt").isNotEmpty())
                .andExpect(jsonPath("$.flags[0]").value("new-channel"));
    }

    @Test
    void changingTheVideoOrTypingAChannelUndoesTheCheck() throws Exception {
        String id = pendingCandidate(PART_1, "Petscop", "Petscop");
        when(oembed.lookup(VideoUrl.parse(PART_1)))
                .thenReturn(Optional.of(new VideoInfo("Petscop", "Petscop", "")));
        check(id);

        // the same channel sent again (the edit form sends every field) keeps the check
        assertThat(patchAsOwner(id, Map.of("author", "Petscop", "note", "Start here.")).get("channelCheckedAt").isTextual()).isTrue();
        assertThat(patchAsOwner(id, Map.of("author", "Petscop Fan")).get("channelCheckedAt").isNull()).isTrue();

        check(id);
        assertThat(patchAsOwner(id, Map.of("url", PART_2)).get("flags").toString()).contains("unchecked");
    }
}
